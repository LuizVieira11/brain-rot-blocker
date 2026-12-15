package com.luizvieira11.brainrotblocker

import android.Manifest
import android.app.NotificationManager
import android.app.admin.DevicePolicyManager
import android.content.ClipData
import android.content.ClipboardManager
import android.net.ConnectivityManager
import android.net.LinkProperties
import android.net.Network
import android.net.NetworkCapabilities
import android.net.VpnService
import android.content.ComponentName
import android.content.Context
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.os.SystemClock
import android.provider.Settings
import android.text.format.DateFormat
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import com.luizvieira11.brainrotblocker.deteccao.AppAlvo
import com.luizvieira11.brainrotblocker.regras.ConfigBloqueio
import com.luizvieira11.brainrotblocker.regras.EstadoSenha
import com.luizvieira11.brainrotblocker.regras.TipoEvento
import com.luizvieira11.brainrotblocker.regras.concluirEsqueci
import com.luizvieira11.brainrotblocker.regras.EstadoTempo
import com.luizvieira11.brainrotblocker.regras.Tema
import com.luizvieira11.brainrotblocker.regras.TextoPausa
import com.luizvieira11.brainrotblocker.regras.servicoLigado
import com.luizvieira11.brainrotblocker.sites.EstadoSites
import com.luizvieira11.brainrotblocker.sites.LeituraDns
import com.luizvieira11.brainrotblocker.ui.Permissoes
import com.luizvieira11.brainrotblocker.ui.Sistema
import java.text.SimpleDateFormat
import java.util.Date
import java.util.TimeZone
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal val SEM_REDE = LeituraDns(ativo = false, nome = null, temRede = false)

internal fun LinkProperties.leituraDns() = LeituraDns(isPrivateDnsActive, privateDnsServerName, temRede = true)

/**
 * A rede padrão vista por callback: no Android recente `activeNetwork` pode vir nulo
 * sem estado sincronizado, mas o callback entrega o que mudou. Um registro por processo.
 */
private object RedeAtual : ConnectivityManager.NetworkCallback() {
    @Volatile
    var leitura = SEM_REDE
        private set
    private var ouvindo = false

    /** Só a thread principal. */
    fun ouvir(context: Context) {
        if (ouvindo) return
        ouvindo = true
        context.getSystemService(ConnectivityManager::class.java).registerDefaultNetworkCallback(this)
    }

    override fun onLinkPropertiesChanged(network: Network, linkProperties: LinkProperties) {
        leitura = linkProperties.leituraDns()
    }

    override fun onLost(network: Network) {
        leitura = SEM_REDE
    }
}

internal class SistemaAndroid(
    private val activity: ComponentActivity,
    private val pedirPermissaoVpn: (Intent, (Boolean) -> Unit) -> Unit = { _, aoResultado -> aoResultado(false) },
    private val pedirPermissaoNotificacoes: () -> Unit,
) : Sistema {
    private val preferencias = Preferencias(activity)

    init {
        RedeAtual.ouvir(activity.applicationContext)
    }

    override val android13 = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    override val versaoApp: String = activity.packageManager.getPackageInfo(activity.packageName, 0).versionName.orEmpty()

    // DESIGN 4.7: 24 h em português; no resto, o que o aparelho usa.
    override val hora24: Boolean
        get() = activity.resources.configuration.locales[0].language == "pt" || DateFormat.is24HourFormat(activity)

    override fun permissoes() = Permissoes(
        acessibilidade = servicoLigado(
            Settings.Secure.getString(activity.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES),
            activity.packageName,
            BloqueioAccessibilityService::class.java.name,
        ),
        bateriaLiberada = activity.getSystemService(PowerManager::class.java)
            .isIgnoringBatteryOptimizations(activity.packageName),
        notificacoes = activity.getSystemService(NotificationManager::class.java).areNotificationsEnabled(),
    )

    private fun abrir(intent: Intent): Boolean = try {
        activity.startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    }

    private fun doApp() = Uri.fromParts("package", activity.packageName, null)

    override fun abrirAcessibilidade() = abrir(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))

    // Spec 3.4: só abre a tela; o app não pede a isenção.
    override fun abrirBateria() {
        abrir(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
    }

    override fun pedirNotificacoes() {
        if (!android13) return
        val concedida = activity.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        // Sem explicação a mostrar depois de um pedido: o sistema não pergunta de novo.
        val negadaDeVez = preferencias.pediuNotificacoes &&
            !activity.shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS)
        if (concedida || negadaDeVez) {
            abrir(
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, activity.packageName),
            )
        } else {
            preferencias.pediuNotificacoes = true
            pedirPermissaoNotificacoes()
        }
    }

    override fun abrirIdioma() {
        if (android13) abrir(Intent(Settings.ACTION_APP_LOCALE_SETTINGS, doApp()))
    }

    override fun versaoInstalada(app: AppAlvo): Long? =
        app.pacotes.firstNotNullOfOrNull { versaoDoPacote(activity.packageManager, it) }

    override fun lerConfig() = preferencias.lerConfig()
    override fun salvarConfig(config: ConfigBloqueio) = preferencias.salvarConfig(config)
    override fun lerTema() = preferencias.lerTema()
    override fun salvarTema(tema: Tema) = preferencias.salvarTema(tema)
    override fun lerSaude() = preferencias.lerSaude()
    override fun tempoAtual() = preferencias.tempoAtual()
    override fun salvarTempo(tempo: EstadoTempo) = preferencias.salvar(tempo)

    // RN-44: sem gravar; quem grava a remoção e avisa é o serviço.
    override fun lerSenha() = concluirEsqueci(preferencias.lerSenha(), preferencias.tempoAtual().tma)

    override fun salvarSenha(senha: EstadoSenha) {
        // As esperas são medidas em TMA: gravá-lo junto evita que um reinício as estique (RN-43, RN-44).
        preferencias.salvar(preferencias.tempoAtual())
        preferencias.salvarSenha(senha)
    }

    override suspend fun criarSenha(senha: String) = medir { SenhaHasher.criar(senha) }
    override suspend fun confereSenha(senha: String, estado: EstadoSenha) = medir { SenhaHasher.confere(senha, estado) }

    /** RN-40: fora da thread principal. No debug, só o tempo vai para o log. */
    private suspend fun <T> medir(calculo: () -> T): T = withContext(Dispatchers.Default) {
        val inicio = SystemClock.elapsedRealtime()
        calculo().also {
            if (BuildConfig.DEBUG) Log.d("BrainRotBlocker", "pbkdf2=${SystemClock.elapsedRealtime() - inicio}ms")
        }
    }

    override fun lerHistorico() = preferencias.lerHistorico()
    override fun registrar(tipo: TipoEvento) = preferencias.registrar(tipo)

    private val politicas get() = activity.getSystemService(DevicePolicyManager::class.java)
    private val admin get() = ComponentName(activity, AdminReceiver::class.java)

    override fun adminAtivo() = politicas.isAdminActive(admin)

    override fun ativarAdmin() {
        abrir(
            Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN)
                .putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, admin)
                .putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION, activity.getString(R.string.admin_explicacao)),
        )
    }

    override fun desativarAdmin() = politicas.removeActiveAdmin(admin)

    override fun dataHora(epochMs: Long): String {
        val locale = activity.resources.configuration.locales[0]
        val padrao = DateFormat.getBestDateTimePattern(locale, if (hora24) "ddMMyyyyHHmm" else "ddMMyyyyhhmma")
        return SimpleDateFormat(padrao, locale).format(Date(epochMs))
    }

    override fun dnsPrivado() = RedeAtual.leitura

    override fun abrirRede() = abrir(Intent(Settings.ACTION_WIRELESS_SETTINGS))

    override fun copiar(texto: String) {
        activity.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText(null, texto))
    }

    override fun lerSites() = preferencias.lerSites()
    override fun salvarSites(sites: EstadoSites) = preferencias.salvarSites(sites)

    override fun vpnAtiva(): Boolean = DnsVpnService.ativa

    override fun outraVpnAtiva(): Boolean {
        if (DnsVpnService.ativa) return false
        val cm = activity.getSystemService(ConnectivityManager::class.java)
        return cm.allNetworks.any { rede ->
            cm.getNetworkCapabilities(rede)?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true
        }
    }

    override fun ligarVpn(aoResultado: (Boolean) -> Unit) {
        val preparar = VpnService.prepare(activity)
        if (preparar == null) {
            iniciarServicoVpn()
            aoResultado(true)
        } else {
            pedirPermissaoVpn(preparar) { aceitou ->
                if (aceitou) iniciarServicoVpn()
                aoResultado(aceitou)
            }
        }
    }

    override fun desligarVpn() {
        activity.startService(
            Intent(activity, DnsVpnService::class.java).setAction(DnsVpnService.ACAO_DESLIGAR_APP),
        )
    }

    override fun abrirVpnSistema(): Boolean = abrir(Intent(Settings.ACTION_VPN_SETTINGS))

    private fun iniciarServicoVpn() {
        val intent = Intent(activity, DnsVpnService::class.java).setAction(DnsVpnService.ACAO_LIGAR)
        activity.startForegroundService(intent)
    }

    override fun agoraEpochMs() = System.currentTimeMillis()
    override fun offsetFusoMin(epochMs: Long) = offsetFusoMinLocal(epochMs)

    override fun mostrarPausa(textos: TextoPausa, fimEpochMs: Long) = notificarPausa(activity, textos, fimEpochMs)
    override fun cancelarPausa() = cancelarNotificacaoPausa(activity)

    override fun ajustarBarras(topoEscuro: Boolean, baixoEscuro: Boolean) {
        fun estilo(escuro: Boolean) = if (escuro) {
            SystemBarStyle.dark(Color.TRANSPARENT)
        } else {
            SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        }
        activity.enableEdgeToEdge(statusBarStyle = estilo(topoEscuro), navigationBarStyle = estilo(baixoEscuro))
    }
}

internal fun offsetFusoMinLocal(epochMs: Long): Int = TimeZone.getDefault().getOffset(epochMs) / 60_000

internal fun versaoDoPacote(pm: PackageManager, pacote: String): Long? = try {
    pm.getPackageInfo(pacote, 0).longVersionCode
} catch (_: PackageManager.NameNotFoundException) {
    null
}

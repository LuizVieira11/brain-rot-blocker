package com.luizvieira11.brainrotblocker

import android.Manifest
import android.app.NotificationManager
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.text.format.DateFormat
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import com.luizvieira11.brainrotblocker.deteccao.AppAlvo
import com.luizvieira11.brainrotblocker.regras.ConfigBloqueio
import com.luizvieira11.brainrotblocker.regras.EstadoTempo
import com.luizvieira11.brainrotblocker.regras.Tema
import com.luizvieira11.brainrotblocker.regras.TextoPausa
import com.luizvieira11.brainrotblocker.regras.servicoLigado
import com.luizvieira11.brainrotblocker.ui.Permissoes
import com.luizvieira11.brainrotblocker.ui.Sistema
import java.util.TimeZone

internal class SistemaAndroid(
    private val activity: ComponentActivity,
    private val pedirPermissaoNotificacoes: () -> Unit,
) : Sistema {
    private val preferencias = Preferencias(activity)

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

    override fun versaoInstalada(app: AppAlvo): Long? = app.pacotes.firstNotNullOfOrNull { pacote ->
        try {
            activity.packageManager.getPackageInfo(pacote, 0).longVersionCode
        } catch (_: PackageManager.NameNotFoundException) {
            null
        }
    }

    override fun lerConfig() = preferencias.lerConfig()
    override fun salvarConfig(config: ConfigBloqueio) = preferencias.salvarConfig(config)
    override fun lerTema() = preferencias.lerTema()
    override fun salvarTema(tema: Tema) = preferencias.salvarTema(tema)
    override fun lerSaude() = preferencias.lerSaude()
    override fun tempoAtual() = preferencias.tempoAtual()
    override fun salvarTempo(tempo: EstadoTempo) = preferencias.salvar(tempo)

    override fun agoraEpochMs() = System.currentTimeMillis()
    override fun offsetFusoMin(epochMs: Long) = TimeZone.getDefault().getOffset(epochMs) / 60_000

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

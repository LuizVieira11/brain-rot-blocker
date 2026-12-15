package com.luizvieira11.brainrotblocker

import android.accessibilityservice.AccessibilityService
import android.app.ActivityManager
import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.net.ConnectivityManager
import android.net.LinkProperties
import android.net.Network
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.provider.Settings
import android.util.Log
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.TextView
import com.luizvieira11.brainrotblocker.deteccao.AppAlvo
import com.luizvieira11.brainrotblocker.deteccao.ESPERA_CLIQUE_MS
import com.luizvieira11.brainrotblocker.deteccao.EstadoVideo
import com.luizvieira11.brainrotblocker.deteccao.IG_LOGO
import com.luizvieira11.brainrotblocker.deteccao.Saude
import com.luizvieira11.brainrotblocker.deteccao.Tela
import com.luizvieira11.brainrotblocker.deteccao.appDoPacote
import com.luizvieira11.brainrotblocker.deteccao.classificarPorIds
import com.luizvieira11.brainrotblocker.deteccao.deveAvisar
import com.luizvieira11.brainrotblocker.deteccao.exportaArvore
import com.luizvieira11.brainrotblocker.deteccao.filtroDePacotes
import com.luizvieira11.brainrotblocker.deteccao.lerVideo
import com.luizvieira11.brainrotblocker.deteccao.monitoraSaude
import com.luizvieira11.brainrotblocker.deteccao.observarSaude
import com.luizvieira11.brainrotblocker.deteccao.trocaDeVideo
import com.luizvieira11.brainrotblocker.deteccao.vencerTrocado
import com.luizvieira11.brainrotblocker.regras.Acao
import com.luizvieira11.brainrotblocker.regras.Alvo
import com.luizvieira11.brainrotblocker.regras.ConfigBloqueio
import com.luizvieira11.brainrotblocker.regras.EstadoServico
import com.luizvieira11.brainrotblocker.regras.EstadoTempo
import com.luizvieira11.brainrotblocker.regras.INTERVALO_MINIMO_ACAO_MS
import com.luizvieira11.brainrotblocker.regras.JANELA_EVENTOS_MS
import com.luizvieira11.brainrotblocker.regras.Modo
import com.luizvieira11.brainrotblocker.regras.Recurso
import com.luizvieira11.brainrotblocker.regras.TipoEvento
import com.luizvieira11.brainrotblocker.regras.concluirEsqueci
import com.luizvieira11.brainrotblocker.regras.esqueciRestanteMs
import com.luizvieira11.brainrotblocker.regras.temSenha
import com.luizvieira11.brainrotblocker.regras.textoSenhaRemovida
import com.luizvieira11.brainrotblocker.regras.amostrar
import com.luizvieira11.brainrotblocker.regras.atrasoLeitura
import com.luizvieira11.brainrotblocker.regras.avisoUmMinuto
import com.luizvieira11.brainrotblocker.regras.baseDaAmostra
import com.luizvieira11.brainrotblocker.regras.dataLocal
import com.luizvieira11.brainrotblocker.regras.encerraProcesso
import com.luizvieira11.brainrotblocker.regras.leituraVale
import com.luizvieira11.brainrotblocker.regras.mudouFuso
import com.luizvieira11.brainrotblocker.regras.mudouHora
import com.luizvieira11.brainrotblocker.regras.passo
import com.luizvieira11.brainrotblocker.regras.pausaAtiva
import com.luizvieira11.brainrotblocker.regras.restanteParaAvisoPausaMs
import com.luizvieira11.brainrotblocker.regras.telaContavel
import com.luizvieira11.brainrotblocker.regras.textoAvisoUmMinuto
import com.luizvieira11.brainrotblocker.regras.textoAvisoUmMinutoPausa
import com.luizvieira11.brainrotblocker.regras.textoMensagem
import com.luizvieira11.brainrotblocker.regras.textoNotificacaoUmMinutoLimite
import com.luizvieira11.brainrotblocker.regras.textoNotificacaoUmMinutoPausa
import com.luizvieira11.brainrotblocker.regras.textoQuebrada
import com.luizvieira11.brainrotblocker.regras.vigente
import com.luizvieira11.brainrotblocker.regras.MetodoSites
import com.luizvieira11.brainrotblocker.regras.acaoNavegador
import com.luizvieira11.brainrotblocker.regras.navegadoresBloqueados
import com.luizvieira11.brainrotblocker.regras.textoSitesDesligado
import com.luizvieira11.brainrotblocker.regras.textoVpnConflitoDns
import com.luizvieira11.brainrotblocker.regras.textoVpnDerrubada
import com.luizvieira11.brainrotblocker.sites.LeituraDns
import com.luizvieira11.brainrotblocker.sites.dnsEstritoConflitaComVpn
import com.luizvieira11.brainrotblocker.sites.estadoDnsPrivado
import com.luizvieira11.brainrotblocker.sites.eventosSites
import com.luizvieira11.brainrotblocker.sites.navegadores
import com.luizvieira11.brainrotblocker.sites.observarDns
import com.luizvieira11.brainrotblocker.sites.observarVpn
import com.luizvieira11.brainrotblocker.sites.podeNotificarSites
import com.luizvieira11.brainrotblocker.sites.provedor
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.plus
import java.io.File
import java.io.IOException
import java.util.TimeZone

/** Casca do Android: as regras moram em `:shared`. Nada de pacote ou conteúdo em log (RN-14). */
class BloqueioAccessibilityService : AccessibilityService() {

    // DESIGN 5.8: a mensagem falhar não desfaz a ação nem derruba o serviço.
    private val escopo = MainScope() + CoroutineExceptionHandler { _, _ -> }
    private val handler = Handler(Looper.getMainLooper())
    // RN-06, RN-10 e RN-11. Só a thread principal.
    private var estado = EstadoServico()

    // Escrita só na thread principal, ao conectar e a cada mudança feita nas telas; a `leitor` a lê.
    @Volatile
    private var config = ConfigBloqueio(emptySet())
    // Adiado: as telas gravam o estado dos sites e a config em seguida; só o conjunto dos dois vale.
    private val reaplicar = Runnable { aplicarConfig() }
    private val aoMudarConfig = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> reaplicarDepois() }

    // RN-53, RN-58 e RN-59. Só a thread principal.
    private var navegadores = emptySet<String>()
    private var rn58 = false
    private var ultimaLeitura: LeituraDns? = null
    private val aoMudarSites = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> reaplicarDepois() }
    private val redes by lazy { getSystemService(ConnectivityManager::class.java) }
    private var ouvindoRede = false
    // O argumento já traz o que mudou: não consultar o ConnectivityManager aqui dentro.
    private val rede = object : ConnectivityManager.NetworkCallback() {
        override fun onLinkPropertiesChanged(network: Network, linkProperties: LinkProperties) =
            aoMudarDns(linkProperties.leituraDns())

        override fun onLost(network: Network) = aoMudarDns(SEM_REDE)
    }
    private val instalacao = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (!rn58) return
            navegadores = lerNavegadores()
            aplicarConfig()
        }
    }
    private var ouvindoInstalacao = false

    // Tempo (RN-22 a RN-31). Só a thread principal.
    private lateinit var preferencias: Preferencias
    private var tempo = EstadoTempo()
    private var baseParedeMs = 0L
    private var amostraMs: Long? = null
    private var leituraEmAlvo = false
    private var ouvindoRelogio = false

    // RN-44. O ouvinte fica num campo (referência fraca no Android).
    private val alarmes by lazy { getSystemService(AlarmManager::class.java) }
    private val aoMudarSenha = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
        conferirEsqueci()
        // Sem senha a RN-58 termina.
        reaplicarDepois()
    }
    private val fimEsqueci = AlarmManager.OnAlarmListener { conferirEsqueci() }
    private val avisoPausaAlarme = AlarmManager.OnAlarmListener { conferirAvisoPausa() }
    private var pausaAvisadaAteTma: Long? = null
    internal var vpnAtiva: () -> Boolean = { DnsVpnService.ativa }
    private val aoMudarTempo = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
        handler.post {
            if (!destruido) {
                atualizarRelogio()
                agendarAvisoPausa()
            }
        }
    }

    // RN-13. Escrita só na thread principal; a `leitor` lê.
    @Volatile
    private var saude = emptyMap<AppAlvo, Saude>()

    /** App e TMA da leitura anterior na mesma visita. */
    private var saudeAnterior: Pair<AppAlvo, Long>? = null

    @Volatile
    private var simularQuebra = false

    private val tique = Runnable { aoTique() }
    private val relogio = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) = aoMudarRelogio(intent.action)
    }

    // RN-09. Só a thread principal.
    private var video = EstadoVideo()
    private var ultimaLeituraValidaMs: Long? = null
    private var mensagem: View? = null
    private val sumirMensagem = Runnable {
        mensagem?.animate()?.alpha(0f)?.setDuration(FADE_MS)?.withEndAction(::removerMensagem)
    }

    // Consultar a tela de outro app pode levar centenas de ms; na thread principal isso travava a mensagem.
    private val leitor = HandlerThread("leitor").apply { start() }
    private val leitura = Handler(leitor.looper) {
        avaliarTela()
        true
    }

    @Volatile
    private var exportando = false

    // Agendamento das leituras, usado pelas duas threads: sempre sob `agenda`.
    private val agenda = Any()
    private var lendo = false
    private var eventoDuranteLeitura = false
    private var ultimaLeituraMs: Long? = null

    @Volatile
    private var agendadaParaMs = 0L

    private var destruido = false

    override fun onServiceConnected() {
        exportando = exportaArvore(BuildConfig.DEBUG, File(filesDir, "exportar_arvore").exists())
        simularQuebra = BuildConfig.DEBUG && File(filesDir, "simular_quebra").exists()

        preferencias = Preferencias(this)
        aplicarConfig()
        preferencias.ouvirConfig(aoMudarConfig)
        preferencias.registrar(TipoEvento.ACESSIBILIDADE_RELIGADA)
        preferencias.ouvirSenha(aoMudarSenha)
        // shortcut: mudança de hora com o serviço desligado não é vista (RN-30).
        baseParedeMs = baseParede()
        saude = preferencias.lerSaude()
        atualizarRelogio()
        preferencias.salvar(tempo)

        val filtro = IntentFilter(Intent.ACTION_TIME_CHANGED).apply { addAction(Intent.ACTION_TIMEZONE_CHANGED) }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(relogio, filtro, Context.RECEIVER_NOT_EXPORTED)
        } else {
            registerReceiver(relogio, filtro)
        }
        ouvindoRelogio = true

        preferencias.ouvirSites(aoMudarSites)
        preferencias.ouvirTempo(aoMudarTempo)
        // RN-59: CHANGED cobre o pacote reativado.
        val instalados = IntentFilter(Intent.ACTION_PACKAGE_ADDED).apply {
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addDataScheme("package")
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(instalacao, instalados, Context.RECEIVER_NOT_EXPORTED)
        } else {
            registerReceiver(instalacao, instalados)
        }
        ouvindoInstalacao = true
        redes.registerDefaultNetworkCallback(rede, handler)
        ouvindoRede = true
        agendarTique()
        agendarAvisoPausa()
        conferirEsqueci()
        if (BuildConfig.DEBUG) {
            Log.d(ETIQUETA, "conectado modo=${config.modo} pausa=${pausaAtiva(tempo)} pausas=${tempo.pausasHoje}")
        }
    }

    private fun aplicarConfig() {
        config = preferencias.lerConfig() ?: ConfigBloqueio(emptySet())
        // RN-12. O modo captura observa todos os apps conhecidos.
        val monitorados = if (exportando) Recurso.entries.toSet() else config.recursos
        val ativa = navegadoresAtivos()
        // RN-59: a lista é lida quando a RN-58 se ativa.
        if (!ativa) navegadores = emptySet() else if (!rn58) navegadores = lerNavegadores()
        rn58 = ativa
        serviceInfo = serviceInfo.apply {
            packageNames = filtroDePacotes(monitorados, packageName, navegadores).toTypedArray()
        }
        if (BuildConfig.DEBUG) Log.d(ETIQUETA, "rn58=$rn58 navegadores=${navegadores.size}")
        // Um método recém-escolhido vale já para a rede de agora.
        ultimaLeitura?.let(::aoMudarDns)
    }

    private fun reaplicarDepois() {
        handler.removeCallbacks(reaplicar)
        handler.post(reaplicar)
    }

    private fun navegadoresAtivos(): Boolean = navegadoresBloqueados(
        temSenha(preferencias.lerSenha(), preferencias.tempoAtual().tma),
        config.metodoSites,
        preferencias.lerSites(),
    )

    private fun lerNavegadores(): Set<String> = navegadores(
        listOf("http", "https").flatMap { esquema ->
            val endereco = Intent(Intent.ACTION_VIEW, Uri.parse("$esquema://example.com"))
                .addCategory(Intent.CATEGORY_BROWSABLE)
            packageManager.queryIntentActivities(endereco, PackageManager.MATCH_ALL).map { it.activityInfo.packageName }
        },
        packageName,
    )

    /** RN-53 e RN-56: avisa e registra; o app não reverte o DNS. */
    private fun aoMudarDns(leitura: LeituraDns) {
        ultimaLeitura = leitura
        if (destruido) return
        // Lida na hora: o campo pode estar atrás do estado dos sites.
        val atual = preferencias.lerConfig() ?: return
        when (atual.metodoSites) {
            MetodoSites.NENHUM -> return
            MetodoSites.DNS_PRIVADO -> {
                atualizarRelogio()
                val dns = estadoDnsPrivado(leitura.ativo, leitura.nome, provedor(atual.provedorId).hostname, leitura.temRede)
                val antes = preferencias.lerSites()
                val (depois, avisa) = observarDns(antes, dns, tempo.tma)
                if (depois == antes) return
                val senha = temSenha(preferencias.lerSenha(), tempo.tma)
                preferencias.salvarSites(depois)
                eventosSites(antes, depois, senha, atual.metodoSites).forEach { preferencias.registrar(it) }
                if (avisa) {
                    val bloqueados = navegadoresBloqueados(senha, atual.metodoSites, depois)
                    escopo.launch {
                        notificarSites(this@BloqueioAccessibilityService, textoSitesDesligado(bloqueados))
                    }
                }
            }
            MetodoSites.VPN_LOCAL -> {
                if (!vpnAtiva()) return
                atualizarRelogio()
                val conflito = dnsEstritoConflitaComVpn(leitura)
                val antes = preferencias.lerSites()
                val (depois, avisa) = observarVpn(antes, ativa = !conflito, tma = tempo.tma)
                if (depois == antes) return
                val senha = temSenha(preferencias.lerSenha(), tempo.tma)
                preferencias.salvarSites(depois)
                eventosSites(antes, depois, senha, atual.metodoSites).forEach { preferencias.registrar(it) }
                if (avisa) {
                    val bloqueados = navegadoresBloqueados(senha, atual.metodoSites, depois)
                    escopo.launch {
                        notificarSites(this@BloqueioAccessibilityService, textoVpnConflitoDns(bloqueados))
                    }
                }
            }
        }
    }

    /** Relê o gravado: a pausa e o "Retomar" vêm de fora do serviço. */
    private fun atualizarRelogio() {
        tempo = preferencias.tempoAtual()
    }

    private fun baseParede(): Long = System.currentTimeMillis() - SystemClock.elapsedRealtime()

    private fun offsetFusoMin(epochMs: Long): Int = TimeZone.getDefault().getOffset(epochMs) / 60_000

    private fun telaLigada(): Boolean = getSystemService(PowerManager::class.java).isInteractive

    private fun agendarTique() {
        handler.removeCallbacks(tique)
        handler.postDelayed(tique, TIQUE_MS)
    }

    /** RN-25 e RN-27: sem evento, o tempo passa do mesmo jeito. Para sozinho fora dos apps-alvo e sem pausa. */
    private fun aoTique() {
        atualizarRelogio()
        preferencias.salvar(tempo)
        conferirAvisoPausa()
        val ligada = telaLigada()
        if (!ligada) esquecerVisita()
        // "Em app-alvo" vence sem leitura nova: a raiz pode vir nula indefinidamente.
        val ultima = ultimaLeituraValidaMs
        val noAlvo = leituraEmAlvo && ultima != null && SystemClock.elapsedRealtime() - ultima <= PRAZO_ALVO_MS
        if (noAlvo && ligada) {
            synchronized(agenda) { if (!lendo && !leitura.hasMessages(AVALIAR)) agendar(0) }
        }
        if (noAlvo || pausaAtiva(tempo)) agendarTique()
        if (BuildConfig.DEBUG) Log.d(ETIQUETA, "tique alvo=$noAlvo tela=$ligada pausa=${pausaAtiva(tempo)}")
    }

    /** RN-30. */
    private fun aoMudarRelogio(acao: String?) {
        atualizarRelogio()
        val suspeitoAntes = tempo.suspeitoAteTma
        when (acao) {
            Intent.ACTION_TIME_CHANGED -> {
                val base = baseParede()
                tempo = mudouHora(tempo, automatico(Settings.Global.AUTO_TIME), base - baseParedeMs)
                baseParedeMs = base
            }
            Intent.ACTION_TIMEZONE_CHANGED -> tempo = mudouFuso(tempo, automatico(Settings.Global.AUTO_TIME_ZONE))
        }
        preferencias.salvar(tempo)
        if (tempo.suspeitoAteTma != suspeitoAntes) preferencias.registrar(TipoEvento.AJUSTE_HORA)
        if (BuildConfig.DEBUG) Log.d(ETIQUETA, "relogio=$acao suspeitoAte=${tempo.suspeitoAteTma}")
    }

    /** RN-44: remove a senha vencida e avisa, ou agenda o aviso. Alarme inexato, sem permissão (spec 3.4). */
    // shortcut: o alarme vive no processo do serviço; com a Acessibilidade desligada não há aviso (a remoção vale
    // pelo temSenha).
    private fun conferirEsqueci() {
        atualizarRelogio()
        val senha = preferencias.lerSenha()
        alarmes.cancel(fimEsqueci)
        val restante = esqueciRestanteMs(senha, tempo.tma) ?: return
        if (restante > 0) {
            val quando = SystemClock.elapsedRealtime() + restante
            alarmes.set(AlarmManager.ELAPSED_REALTIME, quando, "esqueci", fimEsqueci, handler)
            return
        }
        preferencias.salvarSenha(concluirEsqueci(senha, tempo.tma))
        escopo.launch {
            notificarSenhaRemovida(this@BloqueioAccessibilityService, textoSenhaRemovida())
        }
    }

    /** RN-27: agenda alarme para o último minuto da pausa e avisa uma única vez. */
    private fun agendarAvisoPausa() {
        if (destruido) return
        alarmes.cancel(avisoPausaAlarme)
        val restante = restanteParaAvisoPausaMs(tempo) ?: return
        if (restante == 0L) {
            dispararAvisoUmMinutoPausa()
        } else {
            val quando = SystemClock.elapsedRealtime() + restante
            alarmes.set(AlarmManager.ELAPSED_REALTIME, quando, "pausa1min", avisoPausaAlarme, handler)
        }
    }

    private fun conferirAvisoPausa() {
        if (destruido) return
        atualizarRelogio()
        preferencias.salvar(tempo)
        if (restanteParaAvisoPausaMs(tempo) == 0L) {
            dispararAvisoUmMinutoPausa()
        } else {
            agendarAvisoPausa()
        }
    }

    private fun dispararAvisoUmMinutoPausa() {
        val fim = tempo.pausaAteTma ?: return
        if (pausaAvisadaAteTma == fim) return
        pausaAvisadaAteTma = fim
        escopo.launch {
            mostrarMensagem(textoAvisoUmMinutoPausa())
            notificarAvisoTempo(this@BloqueioAccessibilityService, textoNotificacaoUmMinutoPausa())
        }
    }

    private fun automatico(chave: String): Boolean = Settings.Global.getInt(contentResolver, chave, 1) == 1

    // RN-12: uma leitura por vez. Evento durante a leitura vira uma só, 250 ms depois do fim dela.
    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        // Sonda do modo captura. O evento é reciclado depois do callback: copiar aqui.
        if (exportando && event.eventType == AccessibilityEvent.TYPE_VIEW_SCROLLED) {
            try {
                exportarEvento(event, File(filesDir, "eventos.txt"))
            } catch (_: IOException) {
                // Captura de desenvolvimento: perde só esta linha.
            }
        }
        // RN-09: antes e independente do agendamento; só leitura começada depois daqui consome.
        if (event.eventType == AccessibilityEvent.TYPE_VIEW_SCROLLED &&
            trocaDeVideo(event.className?.toString(), event.scrollDeltaY)
        ) {
            video = video.copy(trocaMs = SystemClock.elapsedRealtime())
        }
        synchronized(agenda) {
            if (lendo) {
                eventoDuranteLeitura = true
            } else if (!leitura.hasMessages(AVALIAR)) {
                agendar(atrasoLeitura(SystemClock.elapsedRealtime(), ultimaLeituraMs))
            }
        }
    }

    private fun agendar(atrasoMs: Long) {
        agendadaParaMs = SystemClock.elapsedRealtime() + atrasoMs
        leitura.sendEmptyMessageDelayed(AVALIAR, atrasoMs)
    }

    /** Roda na thread `leitor`; a ação volta para a principal. */
    private fun avaliarTela() {
        synchronized(agenda) { lendo = true }
        try {
            lerTela()
        } finally {
            synchronized(agenda) {
                lendo = false
                ultimaLeituraMs = SystemClock.elapsedRealtime()
                if (eventoDuranteLeitura) {
                    eventoDuranteLeitura = false
                    if (!leitura.hasMessages(AVALIAR)) agendar(JANELA_EVENTOS_MS)
                }
            }
        }
    }

    private fun lerTela() {
        val inicioMs = SystemClock.elapsedRealtime()
        val raiz = rootInActiveWindow
        if (raiz == null) {
            // RN-25: fora dos apps monitorados a raiz vem nula; sem tela provada, o intervalo não conta.
            handler.post(::esquecerVisita)
            return
        }
        val raizMs = SystemClock.elapsedRealtime() - inicioMs
        // Modo captura não age, para dar para capturar telas bloqueáveis.
        if (exportando) {
            try {
                exportarArvore(raiz, File(filesDir, "arvore.xml"))
            } catch (_: IOException) {
                // Captura de desenvolvimento: o próximo evento tenta de novo.
            }
            return
        }
        val pacote = raiz.packageName?.toString().orEmpty()
        // RN-12: uma busca por ID (feita no processo do app) em vez de ler a árvore inteira.
        val idsInicioMs = SystemClock.elapsedRealtime()
        // Os nós achados servem para o toque (RN-10, RN-11) sem nova busca.
        val nos = mutableMapOf<String, List<AccessibilityNodeInfo>>()
        val app = appDoPacote(pacote)
        val versao = if (app != null && monitoraSaude(config.recursos, app)) versao(pacote) else null
        // RN-13: os IDs que só dizem "conheço esta tela" param de ser buscados quando a contagem desarma.
        val paraSaude = versao != null && saude[app].let { it == null || it.versionCode != versao || it.armada }
        val classificada = classificarPorIds(pacote, config.recursos, paraSaude) { id ->
            val visiveis = raiz.findAccessibilityNodeInfosByViewId(id).filter { it.isVisibleToUser }
            if (visiveis.isEmpty()) return@classificarPorIds null
            nos[id] = visiveis
            visiveis.any { it.isSelected }
        }
        val tela = if (simularQuebra) Tela.DESCONHECIDA else classificada
        val idsMs = SystemClock.elapsedRealtime() - idsInicioMs
        // Só tempos e tipo de ação: nada de pacote, ID ou texto (RN-14).
        if (BuildConfig.DEBUG) Log.d(ETIQUETA, "fila=${inicioMs - agendadaParaMs}ms raiz=${raizMs}ms ids=${idsMs}ms")
        handler.post { if (leituraVale(inicioMs, estado.saida.ultimaAcaoMs)) sair(pacote, tela, versao, nos, inicioMs) }
    }

    internal fun sair(
        pacote: String,
        tela: Tela,
        versao: Long?,
        nos: Map<String, List<AccessibilityNodeInfo>>,
        inicioMs: Long,
    ) {
        // Uma leitura pode terminar depois do onDestroy; as duas rodam na thread principal.
        if (destruido) return
        video = lerVideo(vencerTrocado(video, inicioMs, ultimaLeituraValidaMs), tela, inicioMs)
        ultimaLeituraValidaMs = inicioMs
        leituraEmAlvo = appDoPacote(pacote) != null
        val agindo = contarTempo(pacote, tela, IG_LOGO in nos, inicioMs)
        observarDeteccao(pacote, versao, tela)
        // RN-28: fora de vigência a troca de vídeo não fica guardada.
        if (!agindo) video = EstadoVideo()
        // RN-09: a troca que esta leitura não podia ver precisa de outra, mesmo sem novo evento.
        if (video.trocaMs != null) synchronized(agenda) {
            if (!leitura.hasMessages(AVALIAR)) agendar(JANELA_EVENTOS_MS)
        }
        var ok: Boolean? = null
        // RN-58: fora do `vigente`; horários e pausa não liberam o navegador.
        val navegador = acaoNavegador(pacote, navegadores, pacote in navegadores && navegadoresAtivos())
        val (acao, novo) = passo(
            estado,
            config.recursos,
            config.modoExplorar,
            pacote,
            tela,
            nos.mapValues { (_, achados) -> achados.map { it.isSelected } },
            video.trocado,
            inicioMs,
            SystemClock.elapsedRealtime(),
            agindo,
            navegador,
        ) { toque -> clicar(nos[toque.viewId]?.getOrNull(toque.indice)).also { ok = it } }
        estado = novo
        preferencias.salvar(tempo)
        agendarTique()

        val alvo = when (acao) {
            Acao.Nenhuma -> return
            is Acao.Voltar -> {
                performGlobalAction(GLOBAL_ACTION_BACK)
                acao.alvo
            }
            is Acao.Inicio -> {
                performGlobalAction(GLOBAL_ACTION_HOME)
                if (encerraProcesso(acao, Build.VERSION.SDK_INT)) {
                    // shortcut: espera fixa de 1 s para o app sair do primeiro plano; rever se o processo sobreviver.
                    handler.postDelayed({
                        getSystemService(ActivityManager::class.java).killBackgroundProcesses(pacote)
                    }, 1000)
                }
                acao.alvo
            }
            is Acao.Clicar -> acao.alvo
        }
        if (BuildConfig.DEBUG) Log.d(ETIQUETA, "acao=${acao::class.simpleName}" + ok?.let { " ok=$it" }.orEmpty())
        // Relê mesmo que não chegue outro evento, e só depois da trava de 400 ms (RN-06).
        synchronized(agenda) {
            leitura.removeMessages(AVALIAR)
            agendar(INTERVALO_MINIMO_ACAO_MS)
            // Uma releitura a mais para ver se o toque trocou de tela, mesmo sem evento. Outro `what`:
            // não segura as leituras por evento até lá.
            if (acao is Acao.Clicar) {
                leitura.removeMessages(RELER)
                leitura.sendEmptyMessageDelayed(RELER, ESPERA_CLIQUE_MS)
            }
        }
        escopo.launch { mostrarMensagem(textoMensagem(alvo)) }
        if (acao is Acao.Inicio && acao.alvo == Alvo.Navegador) {
            val (depois, avisa) = podeNotificarSites(preferencias.lerSites(), tempo.tma)
            if (avisa) {
                preferencias.salvarSites(depois)
                val conflito = config.metodoSites == MetodoSites.VPN_LOCAL &&
                    vpnAtiva() &&
                    ultimaLeitura?.let(::dnsEstritoConflitaComVpn) == true
                escopo.launch {
                    val texto = when {
                        conflito -> textoVpnConflitoDns(true)
                        config.metodoSites == MetodoSites.VPN_LOCAL -> textoVpnDerrubada(true)
                        else -> textoSitesDesligado(true)
                    }
                    notificarSites(this@BloqueioAccessibilityService, texto)
                }
            }
        }
    }

    /** RN-25 e RN-24: amostra, avisa e devolve se o bloqueio está vigente (RN-28). */
    private fun contarTempo(pacote: String, tela: Tela, temLogo: Boolean, inicioMs: Long): Boolean {
        atualizarRelogio()
        val epoch = System.currentTimeMillis()
        val offset = offsetFusoMin(epoch)
        val hoje = dataLocal(epoch, offset)
        val contavel = config.modo == Modo.LIMITE_DIARIO && !pausaAtiva(tempo) && telaLigada() &&
            telaContavel(config.recursos, pacote, tela, temLogo)
        val antes = tempo
        val (depois, base) = amostrar(tempo, hoje, amostraMs, contavel, inicioMs)
        tempo = depois
        amostraMs = base
        if (avisoUmMinuto(config, antes, tempo, hoje)) {
            if (BuildConfig.DEBUG) Log.d(ETIQUETA, "aviso=1min")
            escopo.launch {
                mostrarMensagem(textoAvisoUmMinuto())
                notificarAvisoTempo(this@BloqueioAccessibilityService, textoNotificacaoUmMinutoLimite())
            }
        }
        val agindo = vigente(config, tempo, temSenha(preferencias.lerSenha(), tempo.tma), epoch, offset)
        if (BuildConfig.DEBUG) {
            Log.d(ETIQUETA, "tempo contavel=$contavel consumo=${tempo.consumoMs / 1000}s offset=$offset vigente=$agindo")
        }
        return agindo
    }

    private fun versao(pacote: String): Long? = try {
        packageManager.getPackageInfo(pacote, 0).longVersionCode
    } catch (_: PackageManager.NameNotFoundException) {
        null
    }

    /** Sem tela provada em primeiro plano, o intervalo não conta para o limite nem para a detecção. */
    private fun esquecerVisita() {
        amostraMs = baseDaAmostra(amostraMs, telaProvada = false)
        saudeAnterior = null
    }

    /** RN-13. Usa o TMA que [contarTempo] acabou de atualizar. */
    private fun observarDeteccao(pacote: String, versao: Long?, tela: Tela) {
        val app = appDoPacote(pacote)
        if (app == null || versao == null || !telaLigada()) {
            saudeAnterior = null
            return
        }
        val antes = saude[app] ?: Saude()
        val anteriorTma = saudeAnterior?.takeIf { it.first == app }?.second
        var depois = observarSaude(antes, versao, tela != Tela.DESCONHECIDA, tempo.tma, anteriorTma)
        saudeAnterior = app to tempo.tma
        // Sem a permissão de notificação o aviso fica só no Início; a marca vale do mesmo jeito.
        if (deveAvisar(depois)) {
            if (BuildConfig.DEBUG) Log.d(ETIQUETA, "quebrada $app")
            depois = depois.copy(avisado = true)
            escopo.launch { notificarQuebrada(this@BloqueioAccessibilityService, app, textoQuebrada(app)) }
        }
        if (antes.quebrada && !depois.quebrada && BuildConfig.DEBUG) Log.d(ETIQUETA, "desmarcada $app")
        if (depois == antes) return
        saude = saude + (app to depois)
        preferencias.salvarSaude(saude)
    }

    /** No nó ou até 3 níveis acima: o logo não é clicável, o avô dele é. */
    private fun clicar(no: AccessibilityNodeInfo?): Boolean =
        generateSequence(no) { it.parent }.take(4).firstOrNull { it.isClickable }
            ?.performAction(AccessibilityNodeInfo.ACTION_CLICK) == true

    private fun mostrarMensagem(texto: String) {
        handler.removeCallbacks(sumirMensagem)
        removerMensagem()

        val noturno = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK ==
            Configuration.UI_MODE_NIGHT_YES
        // DESIGN 2: inverseSurface e inverseOnSurface.
        val fundo = if (noturno) 0xFFE3E5EE.toInt() else 0xFF2A2E3A.toInt()
        val corTexto = if (noturno) 0xFF2A2E3A.toInt() else 0xFFEEF0F7.toInt()

        val view = TextView(this).apply {
            text = texto
            textSize = 14f
            lineHeight = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 20f, resources.displayMetrics).toInt()
            setTextColor(corTexto)
            background = GradientDrawable().apply {
                setColor(fundo)
                cornerRadius = dp(16).toFloat()
            }
            setPadding(dp(16), dp(12), dp(16), dp(12))
            accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
            alpha = 0f
        }
        val janela = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            y = dp(96)
        }
        getSystemService(WindowManager::class.java).addView(view, janela)
        mensagem = view
        view.animate().alpha(1f).setDuration(FADE_MS)
        handler.postDelayed(sumirMensagem, MENSAGEM_MS)
    }

    private fun removerMensagem() {
        val view = mensagem ?: return
        // Zera antes: se o removeView falhar, a referência não trava as próximas mensagens.
        mensagem = null
        view.animate().cancel()
        try {
            getSystemService(WindowManager::class.java).removeView(view)
        } catch (_: IllegalArgumentException) {
            // A janela já não existe: nada a remover.
        }
    }

    private fun dp(valor: Int): Int = (valor * resources.displayMetrics.density).toInt()

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        destruido = true
        if (::preferencias.isInitialized) {
            preferencias.registrar(TipoEvento.ACESSIBILIDADE_DESLIGADA)
            preferencias.deixarDeOuvirConfig(aoMudarConfig)
            preferencias.deixarDeOuvirSenha(aoMudarSenha)
            preferencias.deixarDeOuvirSites(aoMudarSites)
            preferencias.deixarDeOuvirTempo(aoMudarTempo)
            alarmes.cancel(fimEsqueci)
            alarmes.cancel(avisoPausaAlarme)
        }
        if (ouvindoRelogio) unregisterReceiver(relogio)
        ouvindoRelogio = false
        if (ouvindoInstalacao) unregisterReceiver(instalacao)
        ouvindoInstalacao = false
        if (ouvindoRede) redes.unregisterNetworkCallback(rede)
        ouvindoRede = false
        leitor.quit()
        escopo.cancel()
        handler.removeCallbacksAndMessages(null)
        removerMensagem()
        super.onDestroy()
    }

    private companion object {
        const val ETIQUETA = "BrainRotBlocker"
        const val FADE_MS = 200L
        const val MENSAGEM_MS = 2000L
        const val AVALIAR = 1
        const val RELER = 2
        const val TIQUE_MS = 5_000L
        const val PRAZO_ALVO_MS = 30_000L
    }
}

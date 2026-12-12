package com.luizvieira11.brainrotblocker

import android.accessibilityservice.AccessibilityService
import android.app.ActivityManager
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.widget.TextView
import com.luizvieira11.brainrotblocker.deteccao.EstadoVideo
import com.luizvieira11.brainrotblocker.deteccao.Tela
import com.luizvieira11.brainrotblocker.deteccao.classificarPorIds
import com.luizvieira11.brainrotblocker.deteccao.exportaArvore
import com.luizvieira11.brainrotblocker.deteccao.lerVideo
import com.luizvieira11.brainrotblocker.deteccao.pacotesMonitorados
import com.luizvieira11.brainrotblocker.deteccao.trocaDeVideo
import com.luizvieira11.brainrotblocker.deteccao.vencerTrocado
import com.luizvieira11.brainrotblocker.regras.Acao
import com.luizvieira11.brainrotblocker.regras.EstadoSaida
import com.luizvieira11.brainrotblocker.regras.INTERVALO_MINIMO_ACAO_MS
import com.luizvieira11.brainrotblocker.regras.JANELA_EVENTOS_MS
import com.luizvieira11.brainrotblocker.regras.RECURSOS_FIXOS
import com.luizvieira11.brainrotblocker.regras.Recurso
import com.luizvieira11.brainrotblocker.regras.atrasoLeitura
import com.luizvieira11.brainrotblocker.regras.decidir
import com.luizvieira11.brainrotblocker.regras.encerraProcesso
import com.luizvieira11.brainrotblocker.regras.leituraVale
import com.luizvieira11.brainrotblocker.regras.resolverSaida
import com.luizvieira11.brainrotblocker.regras.textoMensagem
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.plus
import java.io.File
import java.io.IOException

/** Casca do Android: as regras moram em `:shared`. Nada de pacote ou conteúdo em log (RN-14). */
class BloqueioAccessibilityService : AccessibilityService() {

    // DESIGN 5.8: a mensagem falhar não desfaz a ação nem derruba o serviço.
    private val escopo = MainScope() + CoroutineExceptionHandler { _, _ -> }
    private val handler = Handler(Looper.getMainLooper())
    private var estadoSaida = EstadoSaida()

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
        // RN-12. O modo captura observa todos os apps conhecidos.
        val recursos = if (exportando) Recurso.entries.toSet() else RECURSOS_FIXOS
        serviceInfo = serviceInfo.apply { packageNames = pacotesMonitorados(recursos).toTypedArray() }
    }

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
        val raiz = rootInActiveWindow ?: return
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
        val tela = classificarPorIds(pacote) { id ->
            val visiveis = raiz.findAccessibilityNodeInfosByViewId(id).filter { it.isVisibleToUser }
            if (visiveis.isEmpty()) null else visiveis.any { it.isSelected }
        }
        val idsMs = SystemClock.elapsedRealtime() - idsInicioMs
        // Só tempos e tipo de ação: nada de pacote, ID ou texto (RN-14).
        if (BuildConfig.DEBUG) Log.d(ETIQUETA, "fila=${inicioMs - agendadaParaMs}ms raiz=${raizMs}ms ids=${idsMs}ms")
        handler.post { if (leituraVale(inicioMs, estadoSaida.ultimaAcaoMs)) sair(pacote, tela, inicioMs) }
    }

    private fun sair(pacote: String, tela: Tela, inicioMs: Long) {
        // Uma leitura pode terminar depois do onDestroy; as duas rodam na thread principal.
        if (destruido) return
        video = lerVideo(vencerTrocado(video, inicioMs, ultimaLeituraValidaMs), tela, inicioMs)
        ultimaLeituraValidaMs = inicioMs
        // RN-09: a troca que esta leitura não podia ver precisa de outra, mesmo sem novo evento.
        if (video.trocaMs != null) synchronized(agenda) {
            if (!leitura.hasMessages(AVALIAR)) agendar(JANELA_EVENTOS_MS)
        }
        val (acao, estado) = resolverSaida(
            estadoSaida,
            decidir(RECURSOS_FIXOS, pacote, tela, video.trocado),
            SystemClock.elapsedRealtime(),
        )
        estadoSaida = estado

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
        }
        if (BuildConfig.DEBUG) Log.d(ETIQUETA, "acao=${acao::class.simpleName}")
        // Relê mesmo que não chegue outro evento, e só depois da trava de 400 ms (RN-06).
        synchronized(agenda) {
            leitura.removeMessages(AVALIAR)
            agendar(INTERVALO_MINIMO_ACAO_MS)
        }
        escopo.launch { mostrarMensagem(textoMensagem(alvo)) }
    }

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
    }
}

package com.luizvieira11.brainrotblocker

import android.accessibilityservice.AccessibilityService
import android.app.ActivityManager
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.widget.TextView
import com.luizvieira11.brainrotblocker.deteccao.pacotesMonitorados
import com.luizvieira11.brainrotblocker.regras.Acao
import com.luizvieira11.brainrotblocker.regras.RECURSOS_FIXOS
import com.luizvieira11.brainrotblocker.regras.decidir
import com.luizvieira11.brainrotblocker.regras.encerraProcesso
import com.luizvieira11.brainrotblocker.regras.podeAgir
import com.luizvieira11.brainrotblocker.regras.textoMensagem
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/** Casca do Android: as regras moram em `:shared`. Nada de pacote ou conteúdo em log (RN-14). */
class BloqueioAccessibilityService : AccessibilityService() {

    private val escopo = MainScope()
    private val handler = Handler(Looper.getMainLooper())
    private var ultimaAcaoMs: Long? = null
    private var mensagem: View? = null
    private val sumirMensagem = Runnable {
        mensagem?.animate()?.alpha(0f)?.setDuration(FADE_MS)?.withEndAction(::removerMensagem)
    }

    override fun onServiceConnected() {
        // RN-12
        serviceInfo = serviceInfo.apply { packageNames = pacotesMonitorados(RECURSOS_FIXOS).toTypedArray() }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        val pacote = event.packageName?.toString() ?: return
        val acao = decidir(RECURSOS_FIXOS, pacote) as? Acao.Inicio ?: return
        val agora = SystemClock.elapsedRealtime()
        if (!podeAgir(agora, ultimaAcaoMs)) return
        ultimaAcaoMs = agora

        performGlobalAction(GLOBAL_ACTION_HOME)
        if (encerraProcesso(acao, Build.VERSION.SDK_INT)) {
            // shortcut: espera fixa de 1 s para o app sair do primeiro plano; rever se o processo sobreviver.
            handler.postDelayed({
                getSystemService(ActivityManager::class.java).killBackgroundProcesses(pacote)
            }, 1000)
        }
        // A mensagem falhar não desfaz a ação (DESIGN 5.8).
        escopo.launch { runCatching { mostrarMensagem(textoMensagem(acao.alvo)) } }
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
        mensagem?.let {
            it.animate().cancel()
            getSystemService(WindowManager::class.java).removeView(it)
        }
        mensagem = null
    }

    private fun dp(valor: Int): Int = (valor * resources.displayMetrics.density).toInt()

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        escopo.cancel()
        handler.removeCallbacksAndMessages(null)
        removerMensagem()
        super.onDestroy()
    }

    private companion object {
        const val FADE_MS = 200L
        const val MENSAGEM_MS = 2000L
    }
}

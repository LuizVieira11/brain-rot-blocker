package com.luizvieira11.brainrotblocker

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.luizvieira11.brainrotblocker.regras.retomar

/** "Retomar" pela notificação (RN-27). Não exportado: só a notificação do próprio app chega aqui. */
class PausaReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val preferencias = Preferencias(context)
        preferencias.salvar(retomar(preferencias.tempoAtual()))
        cancelarNotificacaoPausa(context)
    }
}

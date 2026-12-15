package com.luizvieira11.brainrotblocker

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.VpnService
import com.luizvieira11.brainrotblocker.regras.MetodoSites
import com.luizvieira11.brainrotblocker.regras.concluirEsqueci
import com.luizvieira11.brainrotblocker.regras.navegadoresBloqueados
import com.luizvieira11.brainrotblocker.regras.temSenha
import com.luizvieira11.brainrotblocker.regras.textoVpnDerrubada
import com.luizvieira11.brainrotblocker.sites.eventosSites
import com.luizvieira11.brainrotblocker.sites.observarVpn
import kotlinx.coroutines.runBlocking

internal class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED && intent.action != Intent.ACTION_MY_PACKAGE_REPLACED) {
            return
        }
        val prefs = Preferencias(context)
        val tempo = prefs.tempoAtual()
        prefs.salvar(tempo)

        val config = prefs.lerConfig() ?: return
        if (config.metodoSites != MetodoSites.VPN_LOCAL) return

        if (VpnService.prepare(context) == null) {
            try {
                context.startForegroundService(
                    Intent(context, DnsVpnService::class.java).setAction(DnsVpnService.ACAO_LIGAR),
                )
                return
            } catch (_: Exception) {
            }
        }

        val antes = prefs.lerSites()
        val (depois, avisa) = observarVpn(antes, ativa = false, tma = tempo.tma)
        prefs.salvarSites(depois)
        val temSenha = temSenha(concluirEsqueci(prefs.lerSenha(), tempo.tma), tempo.tma)
        eventosSites(antes, depois, temSenha, MetodoSites.VPN_LOCAL).forEach { prefs.registrar(it) }
        if (avisa) {
            val nav = navegadoresBloqueados(temSenha, MetodoSites.VPN_LOCAL, depois)
            runBlocking { notificarSites(context, textoVpnDerrubada(nav)) }
        }
    }
}

package com.luizvieira11.brainrotblocker

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.VpnService
import com.luizvieira11.brainrotblocker.regras.MetodoSites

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
            } catch (_: SecurityException) {
            } catch (_: IllegalStateException) {
            }
        }

        registrarQuedaVpn(context, prefs, tempo.tma)
    }
}

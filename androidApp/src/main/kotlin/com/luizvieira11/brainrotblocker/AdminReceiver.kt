package com.luizvieira11.brainrotblocker

import android.app.admin.DeviceAdminReceiver
import android.content.Context
import android.content.Intent
import com.luizvieira11.brainrotblocker.regras.TipoEvento
import com.luizvieira11.brainrotblocker.regras.textoAdminDesativado
import kotlinx.coroutines.runBlocking

/** RN-45: só dificulta a desinstalação; não usa nenhuma política nem impede desativar. */
class AdminReceiver : DeviceAdminReceiver() {
    override fun onDisableRequested(context: Context, intent: Intent): CharSequence =
        context.getString(R.string.admin_aviso_desativar)

    override fun onDisabled(context: Context, intent: Intent) {
        Preferencias(context).registrar(TipoEvento.ADMIN_DESATIVADO)
        runBlocking { notificarAdminDesativado(context, textoAdminDesativado()) }
    }
}

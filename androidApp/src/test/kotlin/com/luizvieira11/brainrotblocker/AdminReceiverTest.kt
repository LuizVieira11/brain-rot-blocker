package com.luizvieira11.brainrotblocker

import android.app.Application
import android.app.NotificationManager
import android.content.Intent
import com.luizvieira11.brainrotblocker.regras.TipoEvento
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class AdminReceiverTest {
    @Test
    fun `RN-45 onDisabled registra ADMIN_DESATIVADO e envia notificacao`() {
        val app: Application = RuntimeEnvironment.getApplication()
        val receiver = AdminReceiver()

        receiver.onDisabled(app, Intent("android.app.action.DEVICE_ADMIN_DISABLED"))

        assertTrue(TipoEvento.ADMIN_DESATIVADO in Preferencias(app).lerHistorico().map { it.tipo })
        val nm = app.getSystemService(NotificationManager::class.java)
        assertTrue(shadowOf(nm).allNotifications.isNotEmpty())
    }
}

package com.luizvieira11.brainrotblocker

import android.net.ConnectivityManager
import com.luizvieira11.brainrotblocker.sites.LeituraDns
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

/** Só este teste constrói `SistemaAndroid`: `RedeAtual` é um `object` e registra uma vez por processo. */
@RunWith(RobolectricTestRunner::class)
class SistemaAndroidTest {

    @Test
    fun dnsPrivado_RN52_comActiveNetworkNulo_leDoCallbackDaRedePadrao() {
        val activity = Robolectric.buildActivity(MainActivity::class.java).get()
        val sistema = SistemaAndroid(activity) {}
        // Simula o app sem a permissão INTERNET: no Android recente `activeNetwork` vem nulo.
        listOf(activity, activity.applicationContext).forEach {
            val redes = it.getSystemService(ConnectivityManager::class.java)
            shadowOf(redes).setDefaultNetworkActive(false)
            assertNull(redes.activeNetwork)
        }

        entregarDnsPrivado(activity.applicationContext, "family.adguard-dns.com")

        assertEquals(LeituraDns(true, "family.adguard-dns.com", true), sistema.dnsPrivado())
    }
}

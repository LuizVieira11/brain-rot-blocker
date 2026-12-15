package com.luizvieira11.brainrotblocker.regras

import java.io.File
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class VpnTextosTest {
    @Test
    fun `RN-56 RN-60 chaves da VPN existem em en e pt e icone existe sem tint`() {
        val en = lerStringsXml("values")
        val pt = lerStringsXml("values-pt")
        listOf(
            "canal_vpn",
            "vpn_notif_titulo",
            "vpn_notif_texto",
            "vpn_derrubada_titulo",
            "vpn_derrubada_texto",
            "vpn_divulgacao_titulo",
            "vpn_divulgacao_corpo",
            "vpn_titulo",
            "lista_pessoal_titulo",
        ).forEach { chave ->
            assertTrue(chave in en, "Falta $chave em values/strings.xml")
            assertTrue(chave in pt, "Falta $chave em values-pt/strings.xml")
        }

        val icone = File("src/commonMain/composeResources/drawable/ic_vpn_lock.xml")
        assertTrue(icone.exists(), "Falta ic_vpn_lock.xml")
        assertFalse("android:tint" in icone.readText(Charsets.UTF_8), "ic_vpn_lock.xml nao pode ter android:tint")
    }
}

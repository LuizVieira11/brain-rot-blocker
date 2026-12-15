package com.luizvieira11.brainrotblocker.regras

import java.io.File
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class VpnTextosTest {
    private val shared = "src/commonMain/composeResources"

    private fun lerChaves(pasta: String): Map<String, String> {
        val xml = File("$shared/$pasta/strings.xml").readText(Charsets.UTF_8)
        return Regex("<string name=\"([^\"]+)\">(.*?)</string>", RegexOption.DOT_MATCHES_ALL)
            .findAll(xml)
            .associate { it.groupValues[1] to it.groupValues[2] }
    }

    @Test
    fun `RN-56 RN-60 chaves da VPN existem em en e pt sem prefixo divulgacao_ e icone existe sem tint`() {
        val en = lerChaves("values")
        val pt = lerChaves("values-pt")
        val obrigatorias = listOf(
            "canal_vpn",
            "vpn_notif_titulo",
            "vpn_notif_texto",
            "vpn_derrubada_titulo",
            "vpn_derrubada_texto",
            "vpn_divulgacao_titulo",
            "vpn_divulgacao_corpo",
            "vpn_titulo",
            "lista_pessoal_titulo",
        )
        obrigatorias.forEach { chave ->
            assertTrue(chave in en, "Falta $chave em values/strings.xml")
            assertTrue(chave in pt, "Falta $chave em values-pt/strings.xml")
            assertFalse(chave.startsWith("divulgacao_"), "Nao usar prefixo divulgacao_ em $chave")
        }

        val icone = File("$shared/drawable/ic_vpn_lock.xml")
        assertTrue(icone.exists(), "Falta ic_vpn_lock.xml")
        assertFalse("android:tint" in icone.readText(Charsets.UTF_8), "ic_vpn_lock.xml nao pode ter android:tint")
    }
}

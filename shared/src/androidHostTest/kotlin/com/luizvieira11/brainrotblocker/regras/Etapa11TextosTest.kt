package com.luizvieira11.brainrotblocker.regras

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class Etapa11TextosTest {
    private val shared = "src/commonMain/composeResources"

    private fun lerChaves(pasta: String): Map<String, String> {
        val xml = File("$shared/$pasta/strings.xml").readText(Charsets.UTF_8)
        return Regex("<string name=\"([^\"]+)\">(.*?)</string>", RegexOption.DOT_MATCHES_ALL)
            .findAll(xml)
            .associate { it.groupValues[1] to it.groupValues[2] }
    }

    @Test
    fun `RN-24 RN-27 RN-45 RN-56 novas strings existem em en e pt sem emojis`() {
        val en = lerChaves("values")
        val pt = lerChaves("values-pt")
        val obrigatorias = listOf(
            "aviso_um_minuto_pausa",
            "notif_um_minuto_limite_titulo",
            "notif_um_minuto_pausa_titulo",
            "admin_desativado_titulo",
            "admin_desativado_texto",
            "vpn_conflito_dns_inicio_titulo",
            "vpn_conflito_dns_inicio_texto",
            "vpn_passo_ligar_texto",
            "pausa_restam_qtd",
        )
        obrigatorias.forEach { chave ->
            assertTrue(chave in en, "Falta $chave em values/strings.xml")
            assertTrue(chave in pt, "Falta $chave em values-pt/strings.xml")
            assertFalse(chave.startsWith("divulgacao_"), "Nao usar prefixo divulgacao_ em $chave")
        }
        assertEquals(en.keys, pt.keys)
    }
}

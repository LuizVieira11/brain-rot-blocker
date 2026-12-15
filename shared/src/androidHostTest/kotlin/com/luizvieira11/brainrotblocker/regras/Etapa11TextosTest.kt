package com.luizvieira11.brainrotblocker.regras

import kotlin.test.Test
import kotlin.test.assertTrue

class Etapa11TextosTest {
    @Test
    fun `RN-24 RN-27 RN-45 RN-56 novas strings existem em en e pt`() {
        val en = lerStringsXml("values")
        val pt = lerStringsXml("values-pt")
        listOf(
            "aviso_um_minuto_pausa",
            "notif_um_minuto_limite_titulo",
            "notif_um_minuto_pausa_titulo",
            "admin_desativado_titulo",
            "admin_desativado_texto",
            "vpn_conflito_dns_inicio_titulo",
            "vpn_conflito_dns_inicio_texto",
            "vpn_passo_ligar_texto",
            "pausa_restam_qtd",
            "pausa_resta_uma",
        ).forEach { chave ->
            assertTrue(chave in en, "Falta $chave em values/strings.xml")
            assertTrue(chave in pt, "Falta $chave em values-pt/strings.xml")
        }
    }
}

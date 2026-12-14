package com.luizvieira11.brainrotblocker.regras

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

/** Lê os XML direto, como o `MensagemTest`. */
class SitesTextosTest {

    private fun confere(pasta: String, esperado: Map<String, String>) {
        val xml = File("src/commonMain/composeResources/$pasta/strings.xml").readText(Charsets.UTF_8)
        val textos = Regex("<string name=\"([^\"]+)\">(.*?)</string>")
            .findAll(xml)
            .associate { it.groupValues[1] to it.groupValues[2] }
        esperado.forEach { (chave, texto) -> assertEquals(texto, textos[chave], "$pasta $chave") }
    }

    @Test
    fun `RN-53 RN-54 RN-58 textos do aviso de sites em pt e en`() {
        confere(
            "values",
            mapOf(
                "sites_desligado_titulo" to "Site blocking turned off",
                "sites_desligado_texto" to "Private DNS was turned off or changed in Settings.",
                "aviso_sites_titulo" to "Private DNS is not active",
                "aviso_sites_texto" to "Adult and malicious sites are not blocked.",
                "aviso_navegadores_texto" to "Browsers blocked until site blocking is back on.",
                "dns_sempre" to "Private DNS is always on: it does not follow your schedules, daily limit or pauses.",
            ),
        )
        confere(
            "values-pt",
            mapOf(
                "sites_desligado_titulo" to "Bloqueio de sites desligado",
                "sites_desligado_texto" to "O DNS privado foi desligado ou trocado nas Configurações.",
                "aviso_sites_titulo" to "O DNS privado não está ativo",
                "aviso_sites_texto" to "Sites adultos e maliciosos não estão bloqueados.",
                "aviso_navegadores_texto" to "Navegadores bloqueados até religar o bloqueio de sites.",
                "dns_sempre" to "O DNS privado vale o tempo todo: não segue os horários, o limite diário nem as pausas.",
            ),
        )
    }
}

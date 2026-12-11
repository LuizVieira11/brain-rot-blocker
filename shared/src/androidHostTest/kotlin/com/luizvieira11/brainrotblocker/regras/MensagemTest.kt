package com.luizvieira11.brainrotblocker.regras

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * RN-15. Lê os XML direto: `getString` depende de `Resources.getSystem()`, que é stub no teste de host.
 */
class MensagemTest {

    @Test
    fun `RN-15 mensagem em portugues para cada alvo`() = confere(
        "values",
        mapOf(
            Recurso.YT_SHORTS to "BrainRotBlocker bloqueou YT Shorts",
            Recurso.YT_APP to "BrainRotBlocker bloqueou YouTube",
            Recurso.IG_REELS to "BrainRotBlocker bloqueou IG Reels",
            Recurso.IG_EXPLORAR to "BrainRotBlocker bloqueou IG Explorar",
            Recurso.IG_PARA_VOCE to "BrainRotBlocker bloqueou IG Para você",
            Recurso.IG_APP to "BrainRotBlocker bloqueou Instagram",
            Recurso.TIKTOK_APP to "BrainRotBlocker bloqueou TikTok",
            Alvo.Navegador to "BrainRotBlocker bloqueou o navegador",
        ),
    )

    @Test
    fun `RN-15 mensagem em ingles para cada alvo`() = confere(
        "values-en",
        mapOf(
            Recurso.YT_SHORTS to "BrainRotBlocker blocked YT Shorts",
            Recurso.YT_APP to "BrainRotBlocker blocked YouTube",
            Recurso.IG_REELS to "BrainRotBlocker blocked IG Reels",
            Recurso.IG_EXPLORAR to "BrainRotBlocker blocked IG Explore",
            Recurso.IG_PARA_VOCE to "BrainRotBlocker blocked IG For you",
            Recurso.IG_APP to "BrainRotBlocker blocked Instagram",
            Recurso.TIKTOK_APP to "BrainRotBlocker blocked TikTok",
            Alvo.Navegador to "BrainRotBlocker blocked the browser",
        ),
    )

    private fun confere(pasta: String, esperado: Map<Alvo, String>) {
        // Um alvo novo sem texto quebra aqui.
        assertEquals(Recurso.entries.size + 1, esperado.size)
        val xml = File("src/commonMain/composeResources/$pasta/strings.xml").readText(Charsets.UTF_8)
        val textos = Regex("<string name=\"([^\"]+)\">(.*?)</string>")
            .findAll(xml)
            .associate { it.groupValues[1] to it.groupValues[2] }
        val modelo = textos.getValue("mensagem_bloqueio")
        esperado.forEach { (alvo, texto) ->
            assertEquals(texto, modelo.replace("%1\$s", textos.getValue(nomeDoAlvo(alvo).key)), "$pasta $alvo")
        }
    }
}

package com.luizvieira11.brainrotblocker.regras

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** RN-60 e spec 3.1. Lê os XML direto, como o `MensagemTest`. */
class TextosTest {

    private val shared = "src/commonMain/composeResources"
    private val android = "../androidApp/src/main/res"

    private fun textos(pasta: String): Map<String, String> {
        val arquivo = File("$pasta/strings.xml")
        if (!arquivo.exists()) return emptyMap()
        return Regex("<string name=\"([^\"]+)\">(.*?)</string>", RegexOption.DOT_MATCHES_ALL)
            .findAll(arquivo.readText(Charsets.UTF_8))
            .associate { it.groupValues[1] to it.groupValues[2] }
    }

    @Test
    fun `RN-60 o padrao e ingles e o portugues fica em values-pt`() {
        assertEquals("BrainRotBlocker blocked %1\$s", textos("$shared/values")["mensagem_bloqueio"])
        assertEquals("BrainRotBlocker bloqueou %1\$s", textos("$shared/values-pt")["mensagem_bloqueio"])
        assertTrue(textos("$android/values")["servico_descricao"].orEmpty().startsWith("Recognizes"))
        assertTrue(textos("$android/values-pt")["servico_descricao"].orEmpty().startsWith("Reconhece"))
        assertFalse(File("$shared/values-en/strings.xml").exists())
        assertFalse(File("$android/values-en/strings.xml").exists())
    }

    @Test
    fun `RN-60 as mesmas chaves nos dois idiomas`() {
        listOf(shared, android).forEach { modulo ->
            val ingles = textos("$modulo/values").keys
            assertTrue(ingles.isNotEmpty(), modulo)
            assertEquals(ingles, textos("$modulo/values-pt").keys, modulo)
        }
    }

    @Test
    fun `RN-60 idiomas declarados para o idioma por app`() {
        val arquivo = File("$android/xml/locales_config.xml")
        val xml = if (arquivo.exists()) arquivo.readText(Charsets.UTF_8) else ""
        listOf("en", "pt-BR").forEach { assertTrue("<locale android:name=\"$it\"" in xml, it) }
    }

    // Spec 3.1: a divulgação em pt é a da spec, na ordem das chaves "divulgacao_".
    @Test
    fun `spec 3-1 divulgacao em portugues igual a da spec`() {
        fun normal(texto: String) = texto.replace("\\n", " ").trim().split(Regex("\\s+")).joinToString(" ")
        val bloco = File("../spec/ESPECIFICACAO.md").readText(Charsets.UTF_8)
            .substringAfter("### 3.1").substringAfter("```").substringBefore("```")
        assertTrue(normal(bloco).startsWith("Como o BrainRotBlocker usa a Acessibilidade"))
        val tela = textos("$shared/values-pt").filterKeys { it.startsWith("divulgacao_") }.values.joinToString(" ")
        assertEquals(normal(bloco), normal(tela))
    }

    @Test
    fun `nenhum emoji nos textos`() {
        val emojis = listOf(0x2600..0x27BF, 0x2B00..0x2BFF, 0xFE0F..0xFE0F, 0x1F000..0x1FAFF)
        val arquivos = listOf(shared, android).flatMap { File(it).walk().filter { f -> f.name == "strings.xml" }.toList() }
        assertTrue(arquivos.size >= 4)
        arquivos.forEach { arquivo ->
            val achado = arquivo.readText(Charsets.UTF_8).codePoints().toArray()
                .firstOrNull { codigo -> emojis.any { codigo in it } }
            assertEquals(null, achado, arquivo.path)
        }
    }
}

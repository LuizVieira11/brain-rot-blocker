package com.luizvieira11.brainrotblocker.deteccao

import com.luizvieira11.brainrotblocker.regras.Acao
import com.luizvieira11.brainrotblocker.regras.Recurso
import com.luizvieira11.brainrotblocker.regras.decidir
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

/** RN-13: a conversa do Direct é tela segura, para quem só conversa não parecer detecção quebrada. */
class ClassificadorConversaTest {

    private val conversa = lerFixture("direct-conversa", "instagram/458.0.0.58.163")
    private val todos = AppAlvo.INSTAGRAM.recursos - Recurso.IG_APP

    @Test
    fun `RN-13 conversa do Direct e tela segura e nada age`() {
        assertEquals(Tela.IG_SEGURA, classificar(conversa, todos, paraSaude = true))
        assertEquals(Acao.Nenhuma, decidir(todos, conversa.pacote, classificar(conversa, todos, paraSaude = true)))
    }

    @Test
    fun `RN-12 RN-13 a consulta por ID so procura a conversa para a saude`() {
        val presentes = ids(conversa)
        val consultar = { id: String -> false.takeIf { id in presentes } }
        assertEquals(Tela.IG_SEGURA, classificarPorIds(conversa.pacote, todos, paraSaude = true, consultar = consultar))
        assertEquals(Tela.DESCONHECIDA, classificarPorIds(conversa.pacote, todos, consultar = consultar))
    }

    @Test
    fun `RN-13 o ID da conversa nao aparece em nenhuma outra tela`() {
        val donas = File("src/androidHostTest/resources/fixtures").walk()
            .filter { it.extension == "xml" && "id/direct_thread_header\"" in it.readText() }
            .map { it.name }
            .toList()
        assertEquals(listOf("direct-conversa.xml"), donas)
    }
}

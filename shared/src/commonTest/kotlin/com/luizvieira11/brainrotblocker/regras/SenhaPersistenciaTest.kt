package com.luizvieira11.brainrotblocker.regras

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class SenhaPersistenciaTest {

    private val cheio = EstadoSenha("h==", "s==", 1_000, "alg", 6, 123, 456)

    @Test
    fun `RN-33 ida e volta de todos os campos da senha`() {
        assertEquals(cheio, estadoSenhaDeMapa(cheio.paraMapa()))
    }

    @Test
    fun `RN-33 nulo e chave ausente`() {
        assertEquals(setOf("iteracoes", "algoritmo", "errosSeguidos"), EstadoSenha().paraMapa().keys)
    }

    @Test
    fun `RN-33 numero invalido cai no padrao`() {
        val lido = estadoSenhaDeMapa(
            cheio.paraMapa() + mapOf("iteracoes" to "x", "errosSeguidos" to "", "esperaAteTma" to "y"),
        )
        assertEquals(cheio.copy(iteracoes = ITERACOES_PBKDF2, errosSeguidos = 0, esperaAteTma = null), lido)
    }

    @Test
    fun `RN-33 mapa vazio e sem senha`() {
        assertEquals(EstadoSenha(), estadoSenhaDeMapa(emptyMap()))
        assertFalse(temSenha(estadoSenhaDeMapa(emptyMap()), 0))
    }
}

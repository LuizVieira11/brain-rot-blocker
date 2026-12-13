package com.luizvieira11.brainrotblocker.regras

import com.luizvieira11.brainrotblocker.ui.EstadoApp
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SessaoTest {

    @Test
    fun `RN-42 5 min de TMA expira`() {
        val ate = liberarSessao(1_000)
        assertTrue(sessaoLiberada(ate, 1_000 + 5 * MINUTO_MS - 1))
        assertFalse(sessaoLiberada(ate, 1_000 + 5 * MINUTO_MS))
        assertFalse(sessaoLiberada(null, 0))
    }

    @Test
    fun `RN-42 sair do app expira`() {
        val estado = EstadoApp(primeiroUso = false)
        estado.liberar(0)
        assertTrue(sessaoLiberada(estado.liberadoAteTma, 1))
        estado.aoSairDoApp()
        assertFalse(sessaoLiberada(estado.liberadoAteTma, 1))
    }
}

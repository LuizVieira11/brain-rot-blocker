package com.luizvieira11.brainrotblocker

import com.luizvieira11.brainrotblocker.regras.EstadoSenha
import java.util.Base64
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class SenhaHasherTest {

    private val senha = "Abcdefgh1!"

    private fun criar() = SenhaHasher.criar(senha, iteracoes = 1_000)

    private fun bytes(base64: String?) = Base64.getDecoder().decode(base64.orEmpty()).size

    @Test
    fun `RN-40 hash nao e a senha`() {
        val estado = criar()
        assertNotEquals(senha, estado.hash)
        assertNotEquals(Base64.getEncoder().encodeToString(senha.toByteArray()), estado.hash)
        assertEquals(16, bytes(estado.sal))
        assertEquals(32, bytes(estado.hash))
        assertEquals(1_000, estado.iteracoes)
        assertEquals("PBKDF2WithHmacSHA256", estado.algoritmo)
    }

    @Test
    fun `RN-40 mesma senha com sal diferente gera hash diferente`() {
        val um = criar()
        val outro = criar()
        assertNotEquals(um.sal, outro.sal)
        assertNotEquals(um.hash, outro.hash)
    }

    @Test
    fun `RN-40 confere so a senha certa`() {
        val estado = criar()
        assertTrue(SenhaHasher.confere(senha, estado))
        assertFalse(SenhaHasher.confere("Abcdefgh1?", estado))
        assertFalse(SenhaHasher.confere(senha, EstadoSenha()))
    }

    @Test
    fun `RN-40 padrao usa 120000 iteracoes e confere`() {
        val estado = SenhaHasher.criar(senha)
        assertEquals(120_000, estado.iteracoes)
        assertTrue(SenhaHasher.confere(senha, estado))
    }
}

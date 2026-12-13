package com.luizvieira11.brainrotblocker.regras

import com.luizvieira11.brainrotblocker.regras.FaltaSenha.ESPECIAL
import com.luizvieira11.brainrotblocker.regras.FaltaSenha.MAIUSCULA
import com.luizvieira11.brainrotblocker.regras.FaltaSenha.NUMERO
import com.luizvieira11.brainrotblocker.regras.FaltaSenha.TAMANHO
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SenhaRegrasTest {

    @Test
    fun `RN-40 9 caracteres rejeitado e 10 aceito`() {
        assertEquals(listOf(TAMANHO), faltas("Abcdefg1!"))
        assertEquals(emptyList(), faltas("Abcdefgh1!"))
    }

    @Test
    fun `RN-40 falta maiuscula`() = assertEquals(listOf(MAIUSCULA), faltas("abcdefgh1!"))

    @Test
    fun `RN-40 falta numero`() = assertEquals(listOf(NUMERO), faltas("Abcdefghi!"))

    @Test
    fun `RN-40 falta especial`() = assertEquals(listOf(ESPECIAL), faltas("Abcdefghi1"))

    @Test
    fun `RN-40 A-05 maiuscula conta como letra`() {
        assertTrue(senhaValida("ABCDEFGH1!", "ABCDEFGH1!"))
    }

    @Test
    fun `RN-40 A-05 espaco nao e especial`() = assertEquals(listOf(ESPECIAL), faltas("Abcdefgh1 "))

    @Test
    fun `RN-40 confirmacao diferente rejeitada`() {
        assertFalse(senhaValida("Abcdefgh1!", "Abcdefgh1?"))
        assertTrue(senhaValida("Abcdefgh1!", "Abcdefgh1!"))
    }

    @Test
    fun `RN-40 vazia lista todas as faltas`() =
        assertEquals(listOf(TAMANHO, MAIUSCULA, NUMERO, ESPECIAL), faltas(""))

    @Test
    fun `RN-40 parametros do PBKDF2`() {
        assertEquals(120_000, ITERACOES_PBKDF2)
        assertEquals("PBKDF2WithHmacSHA256", ALGORITMO_SENHA)
        assertEquals(16, TAMANHO_SAL)
    }
}

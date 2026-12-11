package com.luizvieira11.brainrotblocker.regras

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private const val YOUTUBE = "com.google.android.youtube"
private const val INSTAGRAM = "com.instagram.android"
private const val TIKTOK = "com.zhiliaoapp.musically"

class DecisaoTest {

    private val todos = Recurso.entries.toSet()

    @Test
    fun `RN-07 app inteiro em primeiro plano vai para a tela inicial`() {
        listOf(TIKTOK, "com.ss.android.ugc.trill", "com.zhiliaoapp.musically.go").forEach {
            assertEquals(Acao.Inicio(Recurso.TIKTOK_APP), decidir(setOf(Recurso.TIKTOK_APP), it), it)
        }
        assertEquals(Acao.Inicio(Recurso.YT_APP), decidir(setOf(Recurso.YT_APP), YOUTUBE))
        assertEquals(Acao.Inicio(Recurso.IG_APP), decidir(setOf(Recurso.IG_APP), INSTAGRAM))
    }

    @Test
    fun `RN-07 app sem app inteiro ligado nao e bloqueado`() {
        val parciais = setOf(Recurso.YT_SHORTS, Recurso.IG_REELS)
        assertEquals(Acao.Nenhuma, decidir(parciais, YOUTUBE))
        assertEquals(Acao.Nenhuma, decidir(parciais, INSTAGRAM))
        assertEquals(Acao.Nenhuma, decidir(emptySet(), TIKTOK))
    }

    @Test
    fun `RN-07 pacote fora do catalogo nao e bloqueado`() {
        assertEquals(Acao.Nenhuma, decidir(todos, "com.luizvieira11.brainrotblocker"))
        assertEquals(Acao.Nenhuma, decidir(todos, "com.android.chrome"))
    }

    @Test
    fun `RN-07 encerra o processo so no Android 9 a 13`() {
        val inicio = Acao.Inicio(Recurso.TIKTOK_APP)
        assertTrue(encerraProcesso(inicio, 28))
        assertTrue(encerraProcesso(inicio, 33))
        assertFalse(encerraProcesso(inicio, 34))
        assertFalse(encerraProcesso(inicio, 37))
        assertFalse(encerraProcesso(Acao.Nenhuma, 28))
    }

    // Matriz: RN-06 e RN-58 não encerram processo.
    @Test
    fun `RN-07 so a regra de app inteiro encerra processo`() {
        assertFalse(encerraProcesso(Acao.Inicio(Recurso.YT_SHORTS), 28))
        assertFalse(encerraProcesso(Acao.Inicio(Alvo.Navegador), 28))
    }

    @Test
    fun `RN-06 nao age duas vezes em menos de 400 ms`() {
        assertTrue(podeAgir(1000, null))
        assertFalse(podeAgir(1399, 1000))
        assertTrue(podeAgir(1400, 1000))
    }

    @Test
    fun `configuracao fixa da Etapa 1 bloqueia so o TikTok inteiro`() {
        // Guarda: é o padrão da RN-02 que esta etapa sabe executar.
        assertEquals(setOf(Recurso.TIKTOK_APP), RECURSOS_FIXOS)
        assertEquals(Acao.Nenhuma, decidir(RECURSOS_FIXOS, YOUTUBE))
        assertEquals(Acao.Nenhuma, decidir(RECURSOS_FIXOS, INSTAGRAM))
    }
}

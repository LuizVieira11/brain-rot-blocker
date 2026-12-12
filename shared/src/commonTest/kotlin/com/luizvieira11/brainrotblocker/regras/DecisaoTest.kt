package com.luizvieira11.brainrotblocker.regras

import com.luizvieira11.brainrotblocker.deteccao.Tela
import com.luizvieira11.brainrotblocker.deteccao.pacotesMonitorados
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
    fun `configuracao fixa da Etapa 3 bloqueia TikTok inteiro, Shorts e Reels`() {
        // Guarda: é o padrão da RN-02 que esta etapa sabe executar. RN-12: o filtro segue a config.
        assertEquals(setOf(Recurso.TIKTOK_APP, Recurso.YT_SHORTS, Recurso.IG_REELS), RECURSOS_FIXOS)
        assertEquals(Acao.Nenhuma, decidir(RECURSOS_FIXOS, YOUTUBE))
        assertEquals(Acao.Voltar(Recurso.YT_SHORTS), decidir(RECURSOS_FIXOS, YOUTUBE, Tela.YT_SHORTS_PLAYER))
        assertEquals(Acao.Nenhuma, decidir(RECURSOS_FIXOS, INSTAGRAM))
        assertEquals(Acao.Voltar(Recurso.IG_REELS), decidir(RECURSOS_FIXOS, INSTAGRAM, Tela.IG_REELS_ABA))
        assertEquals(
            setOf(TIKTOK, "com.ss.android.ugc.trill", "com.zhiliaoapp.musically.go", YOUTUBE, INSTAGRAM),
            pacotesMonitorados(RECURSOS_FIXOS),
        )
    }

    @Test
    fun `RN-05 player de Shorts com Shorts ligado volta`() {
        assertEquals(
            Acao.Voltar(Recurso.YT_SHORTS),
            decidir(setOf(Recurso.YT_SHORTS), YOUTUBE, Tela.YT_SHORTS_PLAYER),
        )
    }

    @Test
    fun `RN-05 Shorts desligado libera o player`() {
        assertEquals(Acao.Nenhuma, decidir(setOf(Recurso.TIKTOK_APP), YOUTUBE, Tela.YT_SHORTS_PLAYER))
    }

    @Test
    fun `RN-05 tela segura e desconhecida nao bloqueiam`() {
        val shorts = setOf(Recurso.YT_SHORTS)
        assertEquals(Acao.Nenhuma, decidir(shorts, YOUTUBE, Tela.YT_SEGURA))
        assertEquals(Acao.Nenhuma, decidir(shorts, YOUTUBE, Tela.DESCONHECIDA))
    }

    @Test
    fun `RN-07 app inteiro do YouTube vence o Shorts`() {
        assertEquals(
            Acao.Inicio(Recurso.YT_APP),
            decidir(setOf(Recurso.YT_SHORTS, Recurso.YT_APP), YOUTUBE, Tela.YT_SHORTS_PLAYER),
        )
    }

    @Test
    fun `RN-08 aba Reels com Reels ligado volta`() {
        assertEquals(
            Acao.Voltar(Recurso.IG_REELS),
            decidir(setOf(Recurso.IG_REELS), INSTAGRAM, Tela.IG_REELS_ABA),
        )
    }

    @Test
    fun `RN-08 Reels desligado libera a aba`() {
        assertEquals(Acao.Nenhuma, decidir(setOf(Recurso.TIKTOK_APP), INSTAGRAM, Tela.IG_REELS_ABA))
    }

    @Test
    fun `RN-08 tela segura e desconhecida do Instagram nao bloqueiam`() {
        val reels = setOf(Recurso.IG_REELS)
        assertEquals(Acao.Nenhuma, decidir(reels, INSTAGRAM, Tela.IG_SEGURA))
        assertEquals(Acao.Nenhuma, decidir(reels, INSTAGRAM, Tela.DESCONHECIDA))
    }

    @Test
    fun `RN-09 primeiro video do visualizador e liberado`() {
        assertEquals(Acao.Nenhuma, decidir(setOf(Recurso.IG_REELS), INSTAGRAM, Tela.IG_REELS_VISUALIZADOR))
    }

    @Test
    fun `RN-09 troca de video volta e nomeia IG Reels`() {
        assertEquals(
            Acao.Voltar(Recurso.IG_REELS),
            decidir(setOf(Recurso.IG_REELS), INSTAGRAM, Tela.IG_REELS_VISUALIZADOR, videoTrocado = true),
        )
    }

    @Test
    fun `RN-09 Reels desligado libera a troca`() {
        assertEquals(
            Acao.Nenhuma,
            decidir(setOf(Recurso.TIKTOK_APP), INSTAGRAM, Tela.IG_REELS_VISUALIZADOR, videoTrocado = true),
        )
    }

    @Test
    fun `RN-09 troca fora do visualizador nao bloqueia`() {
        val reels = setOf(Recurso.IG_REELS)
        assertEquals(Acao.Nenhuma, decidir(reels, INSTAGRAM, Tela.IG_SEGURA, videoTrocado = true))
        assertEquals(Acao.Nenhuma, decidir(reels, INSTAGRAM, Tela.DESCONHECIDA, videoTrocado = true))
    }

    @Test
    fun `RN-07 RN-09 app inteiro vence o visualizador`() {
        assertEquals(
            Acao.Inicio(Recurso.IG_APP),
            decidir(setOf(Recurso.IG_REELS, Recurso.IG_APP), INSTAGRAM, Tela.IG_REELS_VISUALIZADOR, true),
        )
    }

    @Test
    fun `RN-07 app inteiro do Instagram vence o Reels`() {
        assertEquals(
            Acao.Inicio(Recurso.IG_APP),
            decidir(setOf(Recurso.IG_REELS, Recurso.IG_APP), INSTAGRAM, Tela.IG_REELS_ABA),
        )
    }
}

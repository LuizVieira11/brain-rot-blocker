package com.luizvieira11.brainrotblocker.regras

import com.luizvieira11.brainrotblocker.deteccao.AppAlvo
import kotlin.test.Test
import kotlin.test.assertEquals

class BloqueioTest {

    @Test
    fun `RN-02 todos instalados marcam Shorts, Reels e TikTok`() {
        assertEquals(RECURSOS_FIXOS, preSelecao(AppAlvo.entries.toSet()))
    }

    @Test
    fun `RN-02 TikTok vem marcado mesmo sem estar instalado`() {
        assertEquals(setOf(Recurso.TIKTOK_APP), preSelecao(emptySet()))
        assertEquals(setOf(Recurso.YT_SHORTS, Recurso.TIKTOK_APP), preSelecao(setOf(AppAlvo.YOUTUBE)))
    }

    @Test
    fun `RN-10 RN-11 Explorar e Para voce vem desligados`() {
        val marcados = preSelecao(AppAlvo.entries.toSet())
        assertEquals(emptySet(), marcados.intersect(setOf(Recurso.IG_EXPLORAR, Recurso.IG_PARA_VOCE)))
        assertEquals(4, contarItens(marcados + Recurso.IG_EXPLORAR))
    }

    @Test
    fun `RN-02 chave de app nao instalado liga e desliga`() {
        val ligada = ConfigBloqueio(preSelecao(emptySet())).alternar(Recurso.IG_REELS)
        assertEquals(setOf(Recurso.TIKTOK_APP, Recurso.IG_REELS), ligada.recursos)
        assertEquals(setOf(Recurso.TIKTOK_APP), ligada.alternar(Recurso.IG_REELS).recursos)
    }

    @Test
    fun `RN-03 nada ligado conta zero`() {
        assertEquals(0, contarItens(emptySet()))
    }

    @Test
    fun `RN-03 app inteiro conta um e o modo do Explorar nao conta`() {
        assertEquals(1, contarItens(setOf(Recurso.IG_APP, Recurso.IG_REELS, Recurso.IG_EXPLORAR)))
        assertEquals(3, contarItens(setOf(Recurso.IG_REELS, Recurso.IG_EXPLORAR, Recurso.IG_PARA_VOCE)))
        assertEquals(2, contarItens(setOf(Recurso.IG_APP, Recurso.YT_SHORTS)))
    }

    @Test
    fun `RN-04 app inteiro mostra as outras chaves ligadas e desabilitadas`() {
        val recursos = setOf(Recurso.YT_APP)
        assertEquals(Chave(ligada = true, habilitada = false), chaveVisivel(recursos, Recurso.YT_SHORTS))
        assertEquals(Chave(ligada = true, habilitada = true), chaveVisivel(recursos, Recurso.YT_APP))
        assertEquals(Chave(ligada = false, habilitada = true), chaveVisivel(recursos, Recurso.IG_REELS))
    }

    @Test
    fun `RN-04 desligar o app inteiro devolve o estado anterior`() {
        val antes = ConfigBloqueio(setOf(Recurso.IG_REELS))
        val inteiro = antes.alternar(Recurso.IG_APP)
        // A chave desabilitada não muda nada.
        assertEquals(inteiro, inteiro.alternar(Recurso.IG_EXPLORAR))
        val depois = inteiro.alternar(Recurso.IG_APP)
        assertEquals(antes, depois)
        assertEquals(Chave(ligada = false, habilitada = true), chaveVisivel(depois.recursos, Recurso.IG_EXPLORAR))
    }

    @Test
    fun `RN-10 ligar o Explorar volta para so busca`() {
        val antes = ConfigBloqueio(emptySet(), modoExplorar = ModoExplorar.TUDO)
        assertEquals(ModoExplorar.SO_BUSCA, antes.alternar(Recurso.IG_EXPLORAR).modoExplorar)
        assertEquals(ModoExplorar.TUDO, antes.alternar(Recurso.IG_REELS).modoExplorar)
    }
}

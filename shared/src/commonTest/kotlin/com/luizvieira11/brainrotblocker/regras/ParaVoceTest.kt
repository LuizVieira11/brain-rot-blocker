package com.luizvieira11.brainrotblocker.regras

import com.luizvieira11.brainrotblocker.deteccao.ESPERA_CLIQUE_MS
import com.luizvieira11.brainrotblocker.deteccao.IG_ITEM_MENU
import com.luizvieira11.brainrotblocker.deteccao.IG_LOGO
import com.luizvieira11.brainrotblocker.deteccao.PRAZO_MENU_MS
import com.luizvieira11.brainrotblocker.deteccao.PRAZO_PARA_VOCE_MS
import com.luizvieira11.brainrotblocker.deteccao.PRAZO_VISITA_MS
import com.luizvieira11.brainrotblocker.deteccao.indiceSeguindo
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ParaVoceTest {

    private val recursos = RECURSOS_FIXOS + Recurso.IG_PARA_VOCE
    private val logo = Acao.Clicar(IG_LOGO, Recurso.IG_PARA_VOCE)
    private val seguindo = Acao.Clicar(IG_ITEM_MENU, Recurso.IG_PARA_VOCE, 0)
    private val fechar = Acao.Voltar(Recurso.IG_PARA_VOCE)

    private fun sessao() = Sessao(recursos)

    @Test
    fun `RN-11 no feed inicial toca no logo`() {
        assertEquals(logo, sessao().ler(0, FEED))
    }

    @Test
    fun `RN-11 menu aberto pelo app toca em Seguindo`() {
        val s = sessao()
        s.ler(0, FEED)
        assertEquals(seguindo, s.ler(500, menu()))
    }

    @Test
    fun `RN-11 Seguindo e o item 0 de um menu de exatamente 2 itens`() {
        assertEquals(0, indiceSeguindo(2))
        listOf(0, 1, 3).forEach { assertNull(indiceSeguindo(it), "$it") }
    }

    @Test
    fun `RN-11 menu sem a opcao fecha uma vez e nao tenta de novo`() {
        val s = sessao()
        s.ler(0, FEED)
        assertEquals(Acao.Nenhuma, s.ler(ESPERA_CLIQUE_MS - 1, menu(3)))
        assertEquals(fechar, s.ler(ESPERA_CLIQUE_MS, menu(3)))
        assertEquals(Acao.Nenhuma, s.ler(ESPERA_CLIQUE_MS + 500, menu(3)))
        assertEquals(Acao.Nenhuma, s.ler(ESPERA_CLIQUE_MS + 1_000, FEED))
    }

    @Test
    fun `RN-11 menu ainda desenhando espera os itens`() {
        val s = sessao()
        s.ler(0, FEED)
        assertEquals(Acao.Nenhuma, s.ler(400, menu(1)))
        assertEquals(seguindo, s.ler(500, menu()))
    }

    @Test
    fun `RN-11 toque que nao abre o menu nao se repete`() {
        val s = sessao()
        s.ler(0, FEED)
        assertEquals(Acao.Nenhuma, s.ler(ESPERA_CLIQUE_MS, FEED))
        assertEquals(Acao.Nenhuma, s.ler(PRAZO_PARA_VOCE_MS * 3, FEED))
    }

    @Test
    fun `RN-11 menu que o app nao abriu e ignorado`() {
        val s = sessao()
        assertEquals(Acao.Nenhuma, s.ler(0, menu()))
        assertEquals(Acao.Nenhuma, s.ler(5_000, menu(3)))
    }

    @Test
    fun `RN-11 toque no logo vale por 5 segundos`() {
        val s = sessao()
        s.ler(0, FEED)
        assertEquals(Acao.Nenhuma, s.ler(PRAZO_PARA_VOCE_MS + 1, menu()))
    }

    @Test
    fun `RN-11 menu que continua aberto depois de Seguindo fecha uma vez`() {
        val s = sessao()
        s.ler(0, FEED)
        s.ler(500, menu())
        assertEquals(Acao.Nenhuma, s.ler(500 + ESPERA_CLIQUE_MS - 1, menu()))
        assertEquals(fechar, s.ler(500 + ESPERA_CLIQUE_MS, menu()))
        assertEquals(Acao.Nenhuma, s.ler(1_000 + ESPERA_CLIQUE_MS, menu()))
    }

    @Test
    fun `RN-11 voltar do Seguindo para o feed toca de novo`() {
        val s = sessao()
        s.ler(0, FEED)
        s.ler(500, menu())
        assertEquals(Acao.Nenhuma, s.ler(1_000, SEGUINDO))
        assertEquals(Acao.Nenhuma, s.ler(500 + PRAZO_PARA_VOCE_MS, FEED))
        assertEquals(logo, s.ler(501 + PRAZO_PARA_VOCE_MS, FEED))
    }

    @Test
    fun `RN-11 toque no logo, logo some e menu de 2 itens aos 3 s nao e tocado`() {
        val s = sessao()
        s.ler(0, FEED)
        assertEquals(Acao.Nenhuma, s.ler(400, FEED_ROLADO))
        assertEquals(Acao.Nenhuma, s.ler(3_000, menu()))
    }

    @Test
    fun `RN-11 toque no logo recusado nao arma o menu`() {
        val s = sessao()
        s.ler(0, FEED, ok = false)
        assertEquals(Acao.Nenhuma, s.ler(500, menu()))
        assertEquals(Acao.Nenhuma, s.ler(1_000, FEED))
    }

    @Test
    fun `RN-11 popup desenhando sem menu nem logo ainda aceita o menu`() {
        val s = sessao()
        s.ler(0, FEED)
        assertEquals(Acao.Nenhuma, s.ler(300, SEGUINDO))
        assertEquals(seguindo, s.ler(600, menu()))
    }

    @Test
    fun `RN-11 janela do menu vai ate PRAZO_MENU_MS`() {
        val noPrazo = sessao()
        noPrazo.ler(0, FEED)
        assertEquals(fechar, noPrazo.ler(PRAZO_MENU_MS, menu(3)))
        val depois = sessao()
        depois.ler(0, FEED)
        assertEquals(Acao.Nenhuma, depois.ler(PRAZO_MENU_MS + 1, menu(3)))
        assertEquals(Acao.Nenhuma, depois.ler(PRAZO_MENU_MS + 500, FEED))
    }

    @Test
    fun `RN-11 menu aberto pela pessoa depois do Seguindo nao e mexido`() {
        val s = sessao()
        s.ler(0, FEED)
        assertEquals(seguindo, s.ler(500, menu()))
        s.ler(900, SEGUINDO)
        assertEquals(Acao.Nenhuma, s.ler(1_500, menu()))
        assertEquals(Acao.Nenhuma, s.ler(2_400, menu()))
    }

    @Test
    fun `RN-11 sem o logo nao faz nada`() {
        val s = sessao()
        assertEquals(Acao.Nenhuma, s.ler(0, FEED_ROLADO))
        assertEquals(Acao.Nenhuma, s.ler(1_000, SEGUINDO))
    }

    @Test
    fun `RN-11 a desistencia vale ate 10 minutos sem leitura do Instagram`() {
        fun desistida() = sessao().apply {
            ler(0, FEED)
            ler(ESPERA_CLIQUE_MS, FEED)
        }
        assertEquals(Acao.Nenhuma, desistida().ler(ESPERA_CLIQUE_MS + PRAZO_VISITA_MS, FEED))
        assertEquals(logo, desistida().ler(ESPERA_CLIQUE_MS + PRAZO_VISITA_MS + 1, FEED))
    }

    @Test
    fun `RN-11 chave desligada nao toca`() {
        val s = Sessao(RECURSOS_FIXOS)
        assertEquals(Acao.Nenhuma, s.ler(0, FEED))
        assertEquals(Acao.Nenhuma, s.ler(1_000, menu()))
    }

    @Test
    fun `RN-06 RN-11 nunca vai ao inicio`() {
        listOf(FEED, menu(), menu(3)).forEach { insistente ->
            val s = sessao()
            s.ler(0, FEED)
            (INTERVALO_MINIMO_ACAO_MS..30_000L step INTERVALO_MINIMO_ACAO_MS).forEach { s.ler(it, insistente) }
            assertTrue(s.feitas.none { it is Acao.Inicio }, "${s.feitas}")
            assertTrue(s.feitas.count { it is Acao.Voltar } <= 1, "${s.feitas}")
        }
    }
}

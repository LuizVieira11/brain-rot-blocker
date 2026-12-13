package com.luizvieira11.brainrotblocker.regras

import com.luizvieira11.brainrotblocker.deteccao.Tela
import kotlin.test.Test
import kotlin.test.assertEquals

class ConfiguracaoTest {

    private val todas = setOf("ig_explorar", "ig_explorar_tudo", "ig_para_voce")

    @Test
    fun `RN-10 RN-11 chaves de teste nao valem no release`() {
        assertEquals(RECURSOS_FIXOS to ModoExplorar.SO_BUSCA, configuracaoDeTeste(debug = false, todas))
    }

    @Test
    fun `RN-10 RN-11 sem chave o debug e igual ao release`() {
        assertEquals(RECURSOS_FIXOS to ModoExplorar.SO_BUSCA, configuracaoDeTeste(true, emptySet()))
    }

    @Test
    fun `RN-10 RN-11 cada chave liga o seu recurso`() {
        assertEquals(
            RECURSOS_FIXOS + Recurso.IG_EXPLORAR to ModoExplorar.SO_BUSCA,
            configuracaoDeTeste(true, setOf("ig_explorar")),
        )
        assertEquals(
            RECURSOS_FIXOS + Recurso.IG_EXPLORAR to ModoExplorar.TUDO,
            configuracaoDeTeste(true, setOf("ig_explorar_tudo")),
        )
        assertEquals(
            RECURSOS_FIXOS + Recurso.IG_PARA_VOCE to ModoExplorar.SO_BUSCA,
            configuracaoDeTeste(true, setOf("ig_para_voce")),
        )
    }

    @Test
    fun `RN-10 bloquear tudo vence so busca`() {
        assertEquals(ModoExplorar.TUDO, configuracaoDeTeste(true, todas).second)
    }

    @Test
    fun `RN-07 app inteiro vence Explorar e Para voce`() {
        val recursos = setOf(Recurso.IG_APP, Recurso.IG_EXPLORAR, Recurso.IG_PARA_VOCE)
        listOf(Tela.IG_EXPLORAR_GRADE, Tela.IG_FEED_PARA_VOCE).forEach {
            assertEquals(
                Acao.Inicio(Recurso.IG_APP),
                decidir(
                    recursos, PACOTE_IG, it,
                    acaoExplorar = Acao.Voltar(Recurso.IG_EXPLORAR),
                    acaoParaVoce = Acao.Voltar(Recurso.IG_PARA_VOCE),
                ),
                it.name,
            )
        }
    }
}

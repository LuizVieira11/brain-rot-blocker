package com.luizvieira11.brainrotblocker.regras

import com.luizvieira11.brainrotblocker.deteccao.Tela
import kotlin.test.Test
import kotlin.test.assertEquals

class ConfiguracaoTest {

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

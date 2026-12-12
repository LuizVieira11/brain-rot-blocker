package com.luizvieira11.brainrotblocker.regras

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SaidaTest {

    private val voltar = Acao.Voltar(Recurso.YT_SHORTS)
    private val inicio = Acao.Inicio(Recurso.YT_SHORTS)

    /** Passa os eventos (ação, instante) pela saída e devolve o que seria executado. */
    private fun executar(vararg eventos: Pair<Acao, Long>): List<Acao> {
        var estado = EstadoSaida()
        return eventos.map { (acao, agora) ->
            val (feita, novo) = resolverSaida(estado, acao, agora)
            estado = novo
            feita
        }
    }

    @Test
    fun `RN-06 primeira saida e voltar`() {
        assertEquals(listOf<Acao>(voltar), executar(voltar to 0L))
    }

    @Test
    fun `RN-06 terceira classificacao em 1,5 s vai para o inicio`() {
        assertEquals(listOf(voltar, voltar, inicio), executar(voltar to 0L, voltar to 500L, voltar to 1000L))
    }

    @Test
    fun `RN-06 limite de 1,5 s e inclusivo`() {
        assertEquals(listOf(voltar, voltar, inicio), executar(voltar to 0L, voltar to 700L, voltar to 1500L))
        assertEquals(listOf<Acao>(voltar, voltar, voltar), executar(voltar to 0L, voltar to 700L, voltar to 1501L))
    }

    @Test
    fun `RN-06 acoes a menos de 400 ms sao descartadas`() {
        val (_, depois) = resolverSaida(EstadoSaida(), voltar, 0)
        assertEquals(Acao.Nenhuma to depois, resolverSaida(depois, voltar, 399))
        assertEquals(voltar, resolverSaida(depois, voltar, 400).first)
    }

    @Test
    fun `RN-06 descarte pela trava nao zera a contagem`() {
        assertEquals(
            listOf(voltar, Acao.Nenhuma, voltar, inicio),
            executar(voltar to 0L, voltar to 100L, voltar to 500L, voltar to 1000L),
        )
    }

    @Test
    fun `RN-06 tela liberada recomeca a contagem`() {
        assertEquals(
            listOf(voltar, Acao.Nenhuma, voltar, voltar),
            executar(voltar to 0L, Acao.Nenhuma to 200L, voltar to 500L, voltar to 1000L),
        )
    }

    @Test
    fun `RN-06 depois do inicio a contagem recomeca`() {
        assertEquals(
            listOf(voltar, voltar, inicio, voltar),
            executar(voltar to 0L, voltar to 450L, voltar to 900L, voltar to 1350L),
        )
    }

    // Regressão: a árvore é lida fora da thread principal; uma leitura começada logo depois do
    // "voltar" ainda vê o player antigo e voltaria uma tela a mais.
    @Test
    fun `RN-06 leitura comecada antes de a tela assentar e descartada`() {
        assertTrue(leituraVale(0, null))
        assertFalse(leituraVale(900, 1000))
        assertFalse(leituraVale(1249, 1000))
        assertTrue(leituraVale(1250, 1000))
    }

    @Test
    fun `RN-12 primeiro evento depois de parado le na hora`() {
        assertEquals(0, atrasoLeitura(1000, null))
        assertEquals(0, atrasoLeitura(1000, 500))
    }

    @Test
    fun `RN-12 eventos dentro da janela esperam o fim`() {
        assertEquals(150, atrasoLeitura(1100, 1000))
        assertEquals(0, atrasoLeitura(1250, 1000))
    }

    // A releitura depois da ação precisa passar pela trava: com 250 ms seria descartada.
    @Test
    fun `RN-06 releitura a 400 ms passa pela trava e chega ao inicio`() {
        val releitura = INTERVALO_MINIMO_ACAO_MS
        assertTrue(leituraVale(releitura, 0))
        assertTrue(podeAgir(releitura, 0))
        assertEquals(
            listOf(voltar, voltar, inicio),
            executar(voltar to 0L, voltar to releitura, voltar to 2 * releitura),
        )
    }

    @Test
    fun `RN-07 app inteiro passa pela trava`() {
        val app = Acao.Inicio(Recurso.TIKTOK_APP)
        assertEquals(listOf(app, Acao.Nenhuma, app), executar(app to 0L, app to 399L, app to 400L))
    }

    @Test
    fun `RN-15 ida ao inicio por Shorts nomeia YT Shorts`() {
        val ultima = executar(voltar to 0L, voltar to 450L, voltar to 900L).last()
        assertEquals(Recurso.YT_SHORTS, (ultima as Acao.Inicio).alvo)
    }
}

package com.luizvieira11.brainrotblocker.regras

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ConfigPersistenciaTest {

    private val noite = Faixa(22 * 60, 2 * 60, setOf(DiaSemana.SEX, DiaSemana.SAB))
    private val manha = Faixa(8 * 60, 12 * 60, setOf(DiaSemana.SEG))

    private val cheia = ConfigBloqueio(
        recursos = setOf(Recurso.YT_SHORTS, Recurso.IG_EXPLORAR),
        modoExplorar = ModoExplorar.TUDO,
        modo = Modo.LIMITE_DIARIO,
        faixas = listOf(noite, manha),
        limiteMin = 45,
        diasLimite = setOf(DiaSemana.SEG, DiaSemana.DOM),
        protecaoLigada = false,
    )

    @Test
    fun `RN-33 ida e volta de todos os campos da config`() {
        assertEquals(cheia, configDeMapa(cheia.paraMapa()))
    }

    @Test
    fun `RN-33 config sem nada marcado nao volta ao primeiro uso`() {
        val vazia = ConfigBloqueio(emptySet())
        assertEquals(vazia, configDeMapa(vazia.paraMapa()))
    }

    @Test
    fun `RN-33 sem recursos gravados e primeiro uso`() {
        assertNull(configDeMapa(emptyMap()))
        assertNull(configDeMapa(temaParaMapa(Tema.ESCURO)))
    }

    @Test
    fun `RN-33 faixa malformada e descartada e as outras ficam`() {
        val mapa = cheia.paraMapa() +
            ("faixas" to "lixo;1320-120-SEX,SAB;600-600-SEG;1-2-SEG;480-720-;480-720-SEG;x-720-SEG")
        assertEquals(listOf(noite, manha), configDeMapa(mapa)?.faixas)
    }

    @Test
    fun `RN-61 tema padrao e Sistema`() {
        assertEquals(Tema.SISTEMA, temaDeMapa(emptyMap()))
        assertEquals(Tema.SISTEMA, temaDeMapa(mapOf("tema" to "ROXO")))
    }

    @Test
    fun `RN-61 tema escolhido e persistido`() {
        Tema.entries.forEach { assertEquals(it, temaDeMapa(temaParaMapa(it))) }
    }

    @Test
    fun `RN-27 RN-33 ida e volta das pausas`() {
        val config = cheia.copy(pausas = CotaPausas(mapOf(5 to 0, 15 to 5, 30 to 2), semLimite = true))
        assertEquals(config, configDeMapa(config.paraMapa()))
        assertEquals("5:0,15:5,30:2", config.paraMapa()["pausas"])
    }

    @Test
    fun `RN-27 config antiga vale uma pausa de cada`() {
        val antiga = cheia.paraMapa() - "pausas" - "pausasSemLimite"
        assertEquals(CotaPausas(), configDeMapa(antiga)?.pausas)
    }

    @Test
    fun `RN-27 pausas malformadas ou acima de 5 valem o padrao`() {
        listOf("", "lixo", "5:1,15:1", "5:6,15:1,30:1", "5:-1,15:1,30:1", "5:1,15:x,30:1", "5:1,15:1,30:1,60:1")
            .forEach { texto ->
                val mapa = cheia.paraMapa() + ("pausas" to texto) + ("pausasSemLimite" to "sim")
                assertEquals(CotaPausas(), configDeMapa(mapa)?.pausas, texto)
            }
    }
}

package com.luizvieira11.brainrotblocker.regras

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class PersistenciaTest {

    private val cheio = EstadoTempo(
        tma = 1, ultimoElapsed = 2, bootCount = 3, pausaAteTma = 4, pausasHoje = 2, diaPausas = 6,
        consumoDia = 7, consumoMs = 8, ultimoZeramentoTma = 9, suspeitoAteTma = 10,
    )

    @Test
    fun `RN-33 ida e volta de todos os campos`() {
        assertEquals(10, cheio.paraMapa().size)
        assertEquals(cheio, estadoTempoDeMapa(cheio.paraMapa()))
    }

    @Test
    fun `RN-33 nulo e chave ausente`() {
        val vazio = EstadoTempo()
        listOf("bootCount", "pausaAteTma", "diaPausas", "consumoDia", "suspeitoAteTma").forEach {
            assertFalse(it in vazio.paraMapa(), it)
        }
        assertEquals(vazio, estadoTempoDeMapa(vazio.paraMapa()))
        assertEquals(vazio, estadoTempoDeMapa(emptyMap()))
    }

    private val noite = Faixa(22 * 60, 2 * 60, DiaSemana.entries.toSet())

    @Test
    fun `RN-20 release e sem chave e sempre ligado`() {
        val chaves = setOf("modo_limite", "modo_horarios", "ig_explorar")
        assertEquals(ConfigBloqueio(RECURSOS_FIXOS), configBloqueioDeTeste(false, chaves))
        assertEquals(ConfigBloqueio(RECURSOS_FIXOS), configBloqueioDeTeste(true, emptySet()))
    }

    @Test
    fun `RN-20 chaves de teste escolhem o modo e limite vence horarios`() {
        val limite = configBloqueioDeTeste(true, setOf("modo_limite"))
        assertEquals(ConfigBloqueio(RECURSOS_FIXOS, modo = Modo.LIMITE_DIARIO, limiteMin = 5), limite)
        assertEquals(
            ConfigBloqueio(RECURSOS_FIXOS, modo = Modo.HORARIOS, faixas = listOf(noite)),
            configBloqueioDeTeste(true, setOf("modo_horarios")),
        )
        assertEquals(limite, configBloqueioDeTeste(true, setOf("modo_horarios", "modo_limite")))
    }

    @Test
    fun `RN-10 RN-11 chaves do Instagram continuam na configuracao de teste`() {
        val config = configBloqueioDeTeste(true, setOf("ig_explorar_tudo", "ig_para_voce"))
        assertEquals(RECURSOS_FIXOS + Recurso.IG_EXPLORAR + Recurso.IG_PARA_VOCE, config.recursos)
        assertEquals(ModoExplorar.TUDO, config.modoExplorar)
    }

    @Test
    fun `RN-27 chaves de uso unico pausam e retomam so no debug`() {
        val tempo = EstadoTempo(tma = 100)
        assertEquals(pausar(tempo, 15, 1), aplicarChaves(true, setOf("pausar_15"), tempo, 1))
        val pausado = tempo.copy(pausaAteTma = 500)
        assertEquals(tempo, aplicarChaves(true, setOf("retomar"), pausado, 1))
        assertEquals(tempo, aplicarChaves(false, setOf("pausar_15"), tempo, 1))
        assertEquals(pausado, aplicarChaves(false, setOf("retomar"), pausado, 1))
    }

    @Test
    fun `RN-27 quarta pausa por chave e recusada`() {
        val gasto = EstadoTempo(tma = 100, pausasHoje = 3, diaPausas = 1)
        assertEquals(gasto, aplicarChaves(true, setOf("pausar_5"), gasto, 1))
    }
}

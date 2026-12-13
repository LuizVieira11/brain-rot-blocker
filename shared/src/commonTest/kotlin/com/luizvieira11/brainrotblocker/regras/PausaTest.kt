package com.luizvieira11.brainrotblocker.regras

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PausaTest {

    private val quinze = 15 * MINUTO_MS

    @Test
    fun `RN-27 so 5, 15 ou 30 minutos`() {
        listOf(5, 15, 30).forEach { assertNotNull(pausar(EstadoTempo(), it, 1), "$it") }
        listOf(0, 1, 10, 60).forEach { assertNull(pausar(EstadoTempo(), it, 1), "$it") }
    }

    @Test
    fun `RN-27 pausa de 15 min acaba pelo TMA`() {
        val pausado = assertNotNull(pausar(EstadoTempo(tma = 1_000), 15, 1))
        assertEquals(1_000 + quinze, pausado.pausaAteTma)
        assertTrue(pausaAtiva(pausado.copy(tma = 1_000 + quinze - 1)))
        assertFalse(pausaAtiva(pausado.copy(tma = 1_000 + quinze)))
    }

    @Test
    fun `RN-27 pausa sobrevive a reboot e o tempo desligado nao conta`() {
        val pausado = assertNotNull(pausar(EstadoTempo(tma = 100_000, ultimoElapsed = 100_000, bootCount = 1), 15, 1))
        val religado = atualizarTma(pausado, 60_000, 2)
        assertTrue(pausaAtiva(religado))
        assertFalse(pausaAtiva(atualizarTma(religado, quinze, 2)))
    }

    @Test
    fun `RN-27 retomar encerra`() {
        val pausado = assertNotNull(pausar(EstadoTempo(), 30, 1))
        assertTrue(pausaAtiva(pausado))
        assertFalse(pausaAtiva(retomar(pausado)))
    }

    @Test
    fun `RN-27 recusa pausar de novo durante a pausa`() {
        assertNull(pausar(assertNotNull(pausar(EstadoTempo(), 5, 1)), 15, 1))
    }

    @Test
    fun `RN-27 quarta pausa do dia negada e o dia seguinte libera`() {
        var tempo = EstadoTempo()
        listOf(5, 15, 30).forEach { tempo = retomar(assertNotNull(pausar(tempo, it, 1), "pausa de $it")) }
        assertEquals(3, tempo.pausasHoje)
        assertNull(pausar(tempo, 5, 1))
        assertNull(pausar(tempo, 5, 0), "data que volta não renova as pausas")
        assertEquals(1, assertNotNull(pausar(tempo, 5, 2)).pausasHoje)
    }

    @Test
    fun `RN-27 a pausa nao consome o limite`() {
        val config = ConfigBloqueio(emptySet(), modo = Modo.LIMITE_DIARIO, limiteMin = 5)
        val pausado = assertNotNull(pausar(EstadoTempo(consumoDia = 0, consumoMs = 5 * MINUTO_MS), 5, 0))
        assertFalse(vigente(config, pausado, false, 0, 0))
        assertEquals(5 * MINUTO_MS, pausado.consumoMs)
        assertTrue(vigente(config, retomar(pausado), false, 0, 0))
    }
}

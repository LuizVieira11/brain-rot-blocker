package com.luizvieira11.brainrotblocker.regras

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PausaAvisoTest {
    @Test
    fun `RN-27 restanteParaAvisoPausaMs retorna positivo acima de 1 min e zero no ultimo minuto`() {
        val semPausa = EstadoTempo(tma = 1_000L, pausaAteTma = null)
        assertNull(restanteParaAvisoPausaMs(semPausa))

        val comDoisMin = EstadoTempo(tma = 10_000L, pausaAteTma = 10_000L + 2 * MINUTO_MS)
        assertEquals(MINUTO_MS, restanteParaAvisoPausaMs(comDoisMin))

        val comUmMin = EstadoTempo(tma = 10_000L, pausaAteTma = 10_000L + MINUTO_MS)
        assertEquals(0L, restanteParaAvisoPausaMs(comUmMin))

        val comVinteSeg = EstadoTempo(tma = 10_000L, pausaAteTma = 10_000L + 20_000L)
        assertEquals(0L, restanteParaAvisoPausaMs(comVinteSeg))

        val expirada = EstadoTempo(tma = 20_000L, pausaAteTma = 10_000L)
        assertNull(restanteParaAvisoPausaMs(expirada))
    }

    @Test
    fun `RN-27 avisoUmMinutoPausa dispara uma unica vez ao cruzar 1 min restante`() {
        val antesLonge = EstadoTempo(tma = 10_000L, pausaAteTma = 10_000L + 90_000L)
        val noUltimoMin = EstadoTempo(tma = 40_000L, pausaAteTma = 10_000L + 90_000L)
        val depoisNoUltimoMin = EstadoTempo(tma = 50_000L, pausaAteTma = 10_000L + 90_000L)

        assertFalse(avisoUmMinutoPausa(antesLonge, antesLonge))
        assertTrue(avisoUmMinutoPausa(antesLonge, noUltimoMin))
        assertFalse(avisoUmMinutoPausa(noUltimoMin, depoisNoUltimoMin))
    }
}

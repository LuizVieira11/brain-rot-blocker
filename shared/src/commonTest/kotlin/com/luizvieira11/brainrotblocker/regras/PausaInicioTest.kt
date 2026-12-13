package com.luizvieira11.brainrotblocker.regras

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PausaInicioTest {

    private fun usadas(vezes: Int) = EstadoTempo(pausasHoje = vezes, diaPausas = 10)

    @Test
    fun `RN-27 restam 3, 2, 1 e 0 pausas`() {
        assertEquals(3, pausasRestantes(EstadoTempo(), 10))
        assertEquals(listOf(3, 2, 1, 0), (0..3).map { pausasRestantes(usadas(it), 10) })
    }

    @Test
    fun `RN-27 dia novo volta a 3 e data que volta nao renova`() {
        assertEquals(3, pausasRestantes(usadas(3), 11))
        assertEquals(0, pausasRestantes(usadas(3), 9))
    }

    @Test
    fun `RN-27 fim da pausa em hora de relogio`() {
        val tempo = EstadoTempo(tma = 1_000, pausaAteTma = 1_000 + 5 * MINUTO_MS)
        assertEquals(500_000 + 5 * MINUTO_MS, fimDaPausaEpoch(tempo, 500_000))
    }

    @Test
    fun `RN-27 sem pausa ativa nao ha fim`() {
        assertNull(fimDaPausaEpoch(EstadoTempo(), 500_000))
        assertNull(fimDaPausaEpoch(EstadoTempo(tma = 10, pausaAteTma = 10), 500_000))
    }
}

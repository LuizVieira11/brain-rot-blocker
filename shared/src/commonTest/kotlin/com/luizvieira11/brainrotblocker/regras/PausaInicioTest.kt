package com.luizvieira11.brainrotblocker.regras

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PausaInicioTest {

    private fun usadas(vararg minutos: Int) =
        EstadoTempo(pausasHoje = minutos.size, pausasPorDuracao = minutos.associate { it to 1 }, diaPausas = 10)

    private fun restam(cinco: Int, quinze: Int, trinta: Int) = mapOf(5 to cinco, 15 to quinze, 30 to trinta)

    @Test
    fun `RN-27 restam as pausas de cada duracao`() {
        assertEquals(restam(1, 1, 1), pausasRestantes(EstadoTempo(), 10))
        assertEquals(restam(1, 0, 1), pausasRestantes(usadas(15), 10))
    }

    @Test
    fun `RN-27 dia novo volta a 1 de cada e data que volta nao renova`() {
        assertEquals(restam(1, 1, 1), pausasRestantes(usadas(5, 15, 30), 11))
        assertEquals(restam(0, 0, 0), pausasRestantes(usadas(5, 15, 30), 9))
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

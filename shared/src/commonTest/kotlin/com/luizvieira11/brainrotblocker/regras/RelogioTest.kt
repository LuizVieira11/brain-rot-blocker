package com.luizvieira11.brainrotblocker.regras

import kotlin.test.Test
import kotlin.test.assertEquals

/* Epochs calculados fora do código (node, Date.parse). */
class RelogioTest {

    @Test
    fun `RN-22 mesmo instante em fusos diferentes`() {
        val utc2300 = 1796943600000L // 2026-12-10 23:00 UTC, quinta
        assertEquals(DataLocal(20797, DiaSemana.QUI, 20 * 60, 72_000_000), dataLocal(utc2300, -180))
        assertEquals(DataLocal(20798, DiaSemana.SEX, 0, 0), dataLocal(utc2300, 60))
    }

    @Test
    fun `RN-22 epoch negativo usa divisao com piso`() {
        assertEquals(DataLocal(-1, DiaSemana.QUA, 1439, 86_399_999), dataLocal(-1, 0))
        assertEquals(DataLocal(-1, DiaSemana.QUA, 21 * 60, 75_600_000), dataLocal(0, -180))
    }

    @Test
    fun `RN-22 dia zero e quinta`() {
        assertEquals(DataLocal(0, DiaSemana.QUI, 0, 0), dataLocal(0, 0))
    }

    @Test
    fun `RN-22 virada do ano`() {
        val vespera = 1798759800000L // 2026-12-31 23:30 UTC
        assertEquals(DataLocal(20818, DiaSemana.QUI, 23 * 60 + 30, 84_600_000), dataLocal(vespera, 0))
        assertEquals(DataLocal(20819, DiaSemana.SEX, 30, 1_800_000), dataLocal(vespera, 60))
    }

    @Test
    fun `RN-29 soma dentro do mesmo boot`() {
        val antes = EstadoTempo(tma = 5_000, ultimoElapsed = 1_000, bootCount = 3)
        assertEquals(EstadoTempo(tma = 5_500, ultimoElapsed = 1_500, bootCount = 3), atualizarTma(antes, 1_500, 3))
    }

    @Test
    fun `RN-29 boot novo soma so o elapsed`() {
        val antes = EstadoTempo(tma = 5_000, ultimoElapsed = 1_000, bootCount = 3)
        // Elapsed maior que o anterior: só o bootCount mostra o reinício.
        assertEquals(EstadoTempo(tma = 7_000, ultimoElapsed = 2_000, bootCount = 4), atualizarTma(antes, 2_000, 4))
    }

    @Test
    fun `RN-29 elapsed menor no mesmo boot nao subtrai`() {
        val antes = EstadoTempo(tma = 5_000, ultimoElapsed = 1_000, bootCount = 3)
        assertEquals(EstadoTempo(tma = 5_000, ultimoElapsed = 400, bootCount = 3), atualizarTma(antes, 400, 3))
    }

    @Test
    fun `RN-29 sem bootCount elapsed menor e reinicio`() {
        val antes = EstadoTempo(tma = 5_000, ultimoElapsed = 1_000)
        assertEquals(EstadoTempo(tma = 5_400, ultimoElapsed = 400), atualizarTma(antes, 400, null))
        assertEquals(EstadoTempo(tma = 5_100, ultimoElapsed = 1_100), atualizarTma(antes, 1_100, null))
    }

    @Test
    fun `RN-29 so o que muda e o relogio`() {
        val antes = EstadoTempo(tma = 10, ultimoElapsed = 10, bootCount = 1, pausaAteTma = 99, consumoMs = 7)
        assertEquals(antes.copy(tma = 20, ultimoElapsed = 20), atualizarTma(antes, 20, 1))
    }
}

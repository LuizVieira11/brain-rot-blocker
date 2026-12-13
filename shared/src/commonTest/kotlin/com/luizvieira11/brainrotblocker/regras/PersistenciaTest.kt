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
}

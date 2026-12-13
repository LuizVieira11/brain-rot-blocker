package com.luizvieira11.brainrotblocker.regras

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private const val HORA_MS = 60 * MINUTO_MS

class SuspeitoTest {

    private val antes = EstadoTempo(tma = 1_000)

    @Test
    fun `RN-30 hora manual 3 h adiante marca por 24 h de TMA`() {
        val marcado = mudouHora(antes, automatica = false, discrepanciaMs = 3 * HORA_MS)
        assertEquals(1_000 + 24 * HORA_MS, marcado.suspeitoAteTma)
        assertTrue(suspeito(marcado.copy(tma = 1_000 + 24 * HORA_MS - 1)))
        assertFalse(suspeito(marcado.copy(tma = 1_000 + 24 * HORA_MS)))
    }

    @Test
    fun `RN-30 para tras tambem marca e ate 2 min nao`() {
        assertTrue(suspeito(mudouHora(antes, false, -3 * HORA_MS)))
        assertFalse(suspeito(mudouHora(antes, false, 2 * MINUTO_MS)))
        assertFalse(suspeito(mudouHora(antes, false, -2 * MINUTO_MS)))
        assertTrue(suspeito(mudouHora(antes, false, 2 * MINUTO_MS + 1)))
    }

    @Test
    fun `RN-30 hora automatica nao marca`() {
        assertEquals(antes, mudouHora(antes, automatica = true, discrepanciaMs = 3 * HORA_MS))
    }

    @Test
    fun `RN-30 fuso so marca se manual`() {
        assertTrue(suspeito(mudouFuso(antes, automatico = false)))
        assertEquals(antes, mudouFuso(antes, automatico = true))
    }

    @Test
    fun `RN-30b com senha Horarios vale como Sempre enquanto suspeito`() {
        val horarios = ConfigBloqueio(emptySet(), modo = Modo.HORARIOS)
        val marcado = mudouFuso(antes, automatico = false)
        assertTrue(vigente(horarios, marcado, temSenha = true, agoraEpochMs = 0, offsetFusoMin = 0))
        assertFalse(vigente(horarios, marcado, temSenha = false, agoraEpochMs = 0, offsetFusoMin = 0))
        val vencido = marcado.copy(tma = 1_000 + 24 * HORA_MS)
        assertFalse(vigente(horarios, vencido, temSenha = true, agoraEpochMs = 0, offsetFusoMin = 0))
    }
}

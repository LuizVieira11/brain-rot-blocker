package com.luizvieira11.brainrotblocker.regras

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** RN-24, A-10. */
class AvisoLimiteTest {

    private val cinco = ConfigBloqueio(emptySet(), modo = Modo.LIMITE_DIARIO, limiteMin = 5)
    private val hoje = dataLocal(0, 0) // quinta
    private val quatro = 4 * MINUTO_MS

    private fun com(consumoMs: Long, dia: Long = 0) = EstadoTempo(consumoDia = dia, consumoMs = consumoMs)

    private fun aviso(antes: EstadoTempo, depois: EstadoTempo, config: ConfigBloqueio = cinco) =
        avisoUmMinuto(config, antes, depois, hoje)

    @Test
    fun `RN-24 avisa uma vez ao cruzar o ultimo minuto`() {
        val consumos = (quatro - 10_000..5 * MINUTO_MS step 5_000).toList()
        val avisos = consumos.zipWithNext().filter { (antes, depois) -> aviso(com(antes), com(depois)) }
        assertEquals(listOf(quatro - 5_000 to quatro), avisos)
    }

    @Test
    fun `RN-24 so no limite diario, em dia marcado, com protecao e fora de pausa`() {
        val antes = com(quatro - 5_000)
        val depois = com(quatro)
        assertTrue(aviso(antes, depois))
        assertFalse(aviso(antes, depois, cinco.copy(modo = Modo.SEMPRE)))
        assertFalse(aviso(antes, depois, cinco.copy(modo = Modo.HORARIOS)))
        assertFalse(aviso(antes, depois, cinco.copy(diasLimite = setOf(DiaSemana.SEG))))
        assertFalse(aviso(antes, depois, cinco.copy(protecaoLigada = false)))
        assertFalse(aviso(antes, depois.copy(pausaAteTma = 1)))
    }

    // O registro de ontem vale 0 hoje: virar o dia não é cruzar o último minuto.
    @Test
    fun `RN-24 virada do dia nao gera falso aviso nem esconde o de hoje`() {
        assertFalse(aviso(com(quatro, dia = -1), com(2_000)))
        assertTrue(aviso(com(quatro, dia = -1), com(quatro)))
    }

    @Test
    fun `RN-24 texto em portugues e ingles`() {
        assertEquals("Falta 1 minuto do seu limite de hoje", texto("values-pt"))
        assertEquals("1 minute left of today's limit", texto("values"))
    }

    private fun texto(pasta: String): String? {
        val xml = File("src/commonMain/composeResources/$pasta/strings.xml").readText(Charsets.UTF_8)
        return Regex("<string name=\"aviso_um_minuto\">(.*?)</string>").find(xml)?.groupValues?.get(1)
    }
}

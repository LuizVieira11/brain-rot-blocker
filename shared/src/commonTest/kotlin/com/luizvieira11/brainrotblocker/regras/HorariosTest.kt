package com.luizvieira11.brainrotblocker.regras

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class HorariosTest {

    /** 2026-12-11 (dia 20798) é sexta. */
    private fun em(dia: DiaSemana, hora: Int, minuto: Int = 0) =
        DataLocal(20798L + (dia.ordinal - DiaSemana.SEX.ordinal), dia, hora * 60 + minuto, (hora * 60 + minuto) * 60_000L)

    private val noite = Faixa(22 * 60, 2 * 60, setOf(DiaSemana.SEX))

    @Test
    fun `RN-21 faixa que cruza a meia-noite pertence ao dia do inicio`() {
        assertTrue(faixaVale(noite, em(DiaSemana.SEX, 23)), "sex 23:00")
        assertTrue(faixaVale(noite, em(DiaSemana.SAB, 1, 59)), "sab 01:59")
        assertFalse(faixaVale(noite, em(DiaSemana.SAB, 2)), "sab 02:00")
        assertFalse(faixaVale(noite, em(DiaSemana.SEX, 21, 59)), "sex 21:59")
        assertFalse(faixaVale(noite, em(DiaSemana.SAB, 23)), "sab 23:00")
        assertFalse(faixaVale(noite, em(DiaSemana.SEX, 1)), "sex 01:00 é da quinta")
    }

    @Test
    fun `RN-21 domingo de madrugada e da faixa do sabado e segunda da do domingo`() {
        val sabado = noite.copy(dias = setOf(DiaSemana.SAB))
        val domingo = noite.copy(dias = setOf(DiaSemana.DOM))
        assertTrue(faixaVale(sabado, em(DiaSemana.DOM, 1)))
        assertTrue(faixaVale(domingo, em(DiaSemana.SEG, 1)))
    }

    @Test
    fun `RN-21 inicio inclusivo e fim exclusivo`() {
        val dia = Faixa(9 * 60, 17 * 60, setOf(DiaSemana.SEG))
        assertFalse(faixaVale(dia, em(DiaSemana.SEG, 8, 59)))
        assertTrue(faixaVale(dia, em(DiaSemana.SEG, 9)))
        assertTrue(faixaVale(dia, em(DiaSemana.SEG, 16, 59)))
        assertFalse(faixaVale(dia, em(DiaSemana.SEG, 17)))
        assertFalse(faixaVale(dia, em(DiaSemana.TER, 9)))
        assertTrue(faixaVale(noite, em(DiaSemana.SEX, 22)))
    }

    @Test
    fun `RN-21 validacoes de faixa`() {
        assertTrue(faixaValida(noite))
        assertTrue(faixaValida(Faixa(0, 1435, setOf(DiaSemana.SEG))))
        listOf(
            noite.copy(fimMin = 22 * 60),
            noite.copy(dias = emptySet()),
            noite.copy(inicioMin = 22 * 60 + 1),
            noite.copy(fimMin = 2 * 60 + 4),
            noite.copy(inicioMin = -5),
            noite.copy(fimMin = 1440),
        ).forEach { assertFalse(faixaValida(it), "$it") }
    }

    @Test
    fun `RN-21 no maximo 10 faixas, todas validas, e sobreposicao permitida`() {
        assertTrue(faixasValidas(List(10) { noite }))
        assertFalse(faixasValidas(List(11) { noite }))
        assertFalse(faixasValidas(listOf(noite, noite.copy(dias = emptySet()))))
        assertTrue(faixasValidas(listOf(noite, Faixa(21 * 60, 23 * 60, setOf(DiaSemana.SEX)))))
    }

    @Test
    fun `RN-21 sobreposicao vale se qualquer uma vale`() {
        val cedo = Faixa(21 * 60, 23 * 60, setOf(DiaSemana.SEX))
        val config = ConfigBloqueio(emptySet(), modo = Modo.HORARIOS, faixas = listOf(cedo, noite))
        assertEquals(
            listOf(true, true, true, false),
            listOf(21, 22, 23, 20).map { hora -> config.faixas.any { faixaVale(it, em(DiaSemana.SEX, hora)) } },
        )
    }
}

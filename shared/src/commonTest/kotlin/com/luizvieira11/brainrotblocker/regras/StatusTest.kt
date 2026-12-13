package com.luizvieira11.brainrotblocker.regras

import com.luizvieira11.brainrotblocker.deteccao.AppAlvo
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class StatusTest {

    private val pacote = "com.luizvieira11.brainrotblocker"
    private val classe = "$pacote.BloqueioAccessibilityService"

    private fun ligado(habilitados: String?) = servicoLigado(habilitados, pacote, classe)

    @Test
    fun `RN-32 servico ligado pelo nome completo ou curto`() {
        assertTrue(ligado("$pacote/$classe"))
        assertTrue(ligado("$pacote/.BloqueioAccessibilityService"))
        assertTrue(ligado("a.b/c.D:$pacote/$classe:e.f/.G"))
        assertTrue(ligado("$pacote/$classe".uppercase()))
    }

    @Test
    fun `RN-32 servico desligado`() {
        assertFalse(ligado(null))
        assertFalse(ligado(""))
        assertFalse(ligado("a.b/c.D:e.f/.BloqueioAccessibilityService"))
        assertFalse(ligado("$pacote/.OutroServico"))
    }

    @Test
    fun `RN-63 problemas na ordem Acessibilidade, quebrada, bateria`() {
        assertEquals(
            listOf(Problema.Acessibilidade, Problema.Quebrada(AppAlvo.INSTAGRAM), Problema.Bateria),
            problemas(false, listOf(AppAlvo.INSTAGRAM), true),
        )
    }

    @Test
    fun `RN-63 sem problemas e Protegido`() {
        assertEquals(emptyList(), problemas(true, emptyList(), false))
        assertEquals(EstadoGeral.PROTEGIDO, estadoGeral(emptyList()))
    }

    @Test
    fun `RN-32 RN-63 Acessibilidade desligada e Desligado, o resto e parcial`() {
        assertEquals(EstadoGeral.DESLIGADO, estadoGeral(problemas(false, emptyList(), true)))
        assertEquals(EstadoGeral.PARCIAL, estadoGeral(problemas(true, emptyList(), true)))
        assertEquals(EstadoGeral.PARCIAL, estadoGeral(problemas(true, listOf(AppAlvo.YOUTUBE), false)))
    }

    // 2026-01-02 é uma sexta.
    private val sexta = 20_455L
    private fun em(dia: Long, hora: Int, minuto: Int = 0) = dia * DIA_MS + (hora * 60 + minuto) * MINUTO_MS
    private val noite = listOf(Faixa(22 * 60, 2 * 60, setOf(DiaSemana.SEX)))

    private fun mudanca(agora: Long, faixas: List<Faixa> = noite, offset: Int = 0) =
        proximaMudanca(faixas, agora, offset)?.let { it.dia to it.minuto }

    @Test
    fun `RN-21 RN-28 proxima mudanca antes e dentro da faixa que cruza a meia-noite`() {
        assertEquals(DiaSemana.SEX, dataLocal(em(sexta, 12), 0).diaSemana)
        assertEquals(sexta to 22 * 60, mudanca(em(sexta, 21)))
        assertEquals(sexta + 1 to 2 * 60, mudanca(em(sexta, 23)))
        assertEquals(sexta + 1 to 2 * 60, mudanca(em(sexta + 1, 1, 59)))
    }

    @Test
    fun `RN-21 RN-28 proxima mudanca acha o proximo dia marcado`() {
        assertEquals(sexta + 7 to 22 * 60, mudanca(em(sexta + 1, 2)))
    }

    @Test
    fun `RN-22 proxima mudanca usa a hora local`() {
        assertEquals(sexta to 22 * 60, mudanca(em(sexta, 23, 59), offset = -180))
    }

    @Test
    fun `RN-28 sem faixa nao ha mudanca`() {
        assertNull(mudanca(em(sexta, 21), emptyList()))
    }

    @Test
    fun `RN-21 horario do relogio e arredondado para multiplo de 5`() {
        assertEquals(23 * 60 + 55, arredondarMinuto(23 * 60 + 58))
        assertEquals(0, arredondarMinuto(4))
        assertEquals(480, arredondarMinuto(480))
    }

    @Test
    fun `RN-23 limite anda de 5 em 5 e para em 5 e em 240`() {
        assertEquals(35, ajustarLimite(30, 1))
        assertEquals(25, ajustarLimite(30, -1))
        assertEquals(5, ajustarLimite(5, -1))
        assertEquals(240, ajustarLimite(240, 1))
    }
}

package com.luizvieira11.brainrotblocker.ui

import com.luizvieira11.brainrotblocker.deteccao.AppAlvo
import com.luizvieira11.brainrotblocker.regras.ConfigBloqueio
import com.luizvieira11.brainrotblocker.regras.DiaSemana
import com.luizvieira11.brainrotblocker.regras.Faixa
import com.luizvieira11.brainrotblocker.regras.Modo
import com.luizvieira11.brainrotblocker.regras.Recurso
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class FluxoTest {

    private val permissoes = fluxoInicial(primeiroUso = true).avancar()

    @Test
    fun `primeiro uso vai de boas-vindas ao Inicio na ordem da spec 4-1`() {
        var fluxo = fluxoInicial(primeiroUso = true)
        val paginas = mutableListOf(fluxo.pagina)
        repeat(7) {
            fluxo = fluxo.avancar()
            paginas += fluxo.pagina
        }
        assertEquals(
            listOf(Pagina.BOAS_VINDAS, Pagina.PERMISSOES, Pagina.PRONTO, Pagina.O_QUE, Pagina.QUANDO, Pagina.SITES, Pagina.SENHA, Pagina.INICIO),
            paginas,
        )
        assertFalse(fluxo.primeiroUso)
    }

    @Test
    fun `com config salva abre no Inicio`() {
        assertEquals(Pagina.INICIO, fluxoInicial(primeiroUso = false).pagina)
    }

    @Test
    fun `RN-62 recusar volta a lista com a recusa marcada e o primeiro uso continua`() {
        val recusado = permissoes.abrirDivulgacao().recusar()
        assertEquals(Pagina.PERMISSOES, recusado.pagina)
        assertTrue(recusado.recusou)
        assertFalse(recusado.aceitou)
        assertEquals(Pagina.PRONTO, recusado.avancar().pagina)
    }

    @Test
    fun `RN-62 aceitar marca o aceite e limpa a recusa`() {
        val aceito = permissoes.abrirDivulgacao().recusar().abrirDivulgacao().aceitar()
        assertEquals(Pagina.PERMISSOES, aceito.pagina)
        assertTrue(aceito.aceitou)
        assertFalse(aceito.recusou)
    }

    @Test
    fun `RN-62 voltar na divulgacao nao conta como aceite`() {
        val divulgacao = permissoes.abrirDivulgacao()
        assertEquals(Pagina.DIVULGACAO, divulgacao.pagina)
        val voltou = divulgacao.voltar()
        assertEquals(Pagina.PERMISSOES, voltou?.pagina)
        assertFalse(voltou!!.aceitou)
    }

    @Test
    fun `a divulgacao volta para a tela que a abriu`() {
        val inicio = fluxoInicial(primeiroUso = false)
        assertEquals(Pagina.INICIO, inicio.abrirDivulgacao().recusar().pagina)
        assertEquals(Pagina.AJUSTES, inicio.abrirAjustes().abrirDivulgacao().aceitar().pagina)
    }

    @Test
    fun `voltar segue o caminho ao contrario`() {
        assertNull(fluxoInicial(primeiroUso = true).voltar())
        assertNull(fluxoInicial(primeiroUso = false).voltar())
        assertEquals(Pagina.BOAS_VINDAS, permissoes.voltar()?.pagina)
        assertEquals(Pagina.PERMISSOES, permissoes.avancar().voltar()?.pagina)
        assertEquals(Pagina.PRONTO, permissoes.avancar().avancar().voltar()?.pagina)
        val edicao = fluxoInicial(primeiroUso = false).editar()
        assertEquals(Pagina.O_QUE, edicao.pagina)
        assertEquals(Pagina.INICIO, edicao.voltar()?.pagina)
        assertEquals(Pagina.O_QUE, edicao.avancar().voltar()?.pagina)
        assertEquals(Pagina.INICIO, edicao.avancar().avancar().pagina)
        assertEquals(Pagina.INICIO, fluxoInicial(primeiroUso = false).abrirAjustes().voltar()?.pagina)
    }

    private val faixaPadrao = Faixa(8 * 60, 22 * 60, DiaSemana.entries.toSet())

    @Test
    fun `RN-02 primeiro rascunho vem pre-selecionado e com a faixa padrao`() {
        val rascunho = rascunhoInicial(null, setOf(AppAlvo.YOUTUBE))
        assertEquals(setOf(Recurso.YT_SHORTS, Recurso.TIKTOK_APP), rascunho.recursos)
        assertEquals(listOf(faixaPadrao), rascunho.faixas)
    }

    @Test
    fun `editar parte da config salva`() {
        val salva = ConfigBloqueio(setOf(Recurso.IG_REELS), faixas = listOf(Faixa(0, 60, setOf(DiaSemana.SEG))))
        assertEquals(salva, rascunhoInicial(salva, AppAlvo.entries.toSet()))
        assertEquals(listOf(faixaPadrao), rascunhoInicial(salva.copy(faixas = emptyList()), emptySet()).faixas)
    }

    @Test
    fun `RN-03 RN-21 RN-23 salvar exige item, faixa valida e dia`() {
        val base = rascunhoInicial(null, emptySet())
        assertTrue(podeSalvar(base))
        assertFalse(podeSalvar(base.copy(recursos = emptySet())))
        val horarios = base.copy(modo = Modo.HORARIOS)
        assertTrue(podeSalvar(horarios))
        assertFalse(podeSalvar(horarios.copy(faixas = emptyList())))
        assertFalse(podeSalvar(horarios.copy(faixas = listOf(faixaPadrao.copy(fimMin = 8 * 60)))))
        assertFalse(podeSalvar(horarios.copy(faixas = listOf(faixaPadrao.copy(dias = emptySet())))))
        assertFalse(podeSalvar(base.copy(modo = Modo.LIMITE_DIARIO, diasLimite = emptySet())))
        assertTrue(podeSalvar(base.copy(diasLimite = emptySet())))
    }

    @Test
    fun `RN-04 o resumo nao repete o que o app inteiro cobre`() {
        assertEquals(
            listOf(Recurso.YT_SHORTS, Recurso.IG_APP, Recurso.TIKTOK_APP),
            itensDoResumo(setOf(Recurso.TIKTOK_APP, Recurso.IG_REELS, Recurso.IG_APP, Recurso.YT_SHORTS)),
        )
    }

    @Test
    fun `hora em 24 h e em 12 h`() {
        assertEquals("08:05", horaTexto(485, h24 = true))
        assertEquals("00:00", horaTexto(0, h24 = true))
        assertEquals("12:00 AM", horaTexto(0, h24 = false))
        assertEquals("12:30 PM", horaTexto(750, h24 = false))
        assertEquals("10:00 PM", horaTexto(22 * 60, h24 = false))
    }
}

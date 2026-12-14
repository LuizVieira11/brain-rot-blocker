package com.luizvieira11.brainrotblocker.ui

import kotlin.test.Test
import kotlin.test.assertEquals

class FluxoSitesTest {

    private val inicio = fluxoInicial(primeiroUso = false)
    private val quando = Fluxo(Pagina.QUANDO, primeiroUso = true)

    @Test
    fun `spec 4-1 primeiro uso passa por Sites antes da Senha e Senha volta a Sites`() {
        val sites = quando.avancar()
        assertEquals(Pagina.SITES, sites.pagina)
        assertEquals(Pagina.QUANDO, sites.voltar()?.pagina)
        val senha = sites.avancar()
        assertEquals(Pagina.SENHA, senha.pagina)
        assertEquals(Pagina.SITES, senha.voltar()?.pagina)
    }

    @Test
    fun `Sites volta para quem abriu, Inicio ou Ajustes, mesmo depois do pedido de senha`() {
        listOf(inicio, inicio.abrirAjustes()).forEach { origem ->
            val sites = origem.abrirSites()
            assertEquals(Pagina.SITES, sites.pagina)
            assertEquals(origem.pagina, sites.voltar()?.pagina)
            assertEquals(origem.pagina, sites.avancar().pagina)
            val depois = sites.abrirPedido().voltar()!!
            assertEquals(Pagina.SITES, depois.pagina)
            assertEquals(origem.pagina, depois.avancar().pagina)
        }
    }

    @Test
    fun `guia do DNS volta a Sites e avanca para a Senha no primeiro uso ou para quem abriu`() {
        val primeiro = quando.avancar().abrirDns()
        assertEquals(Pagina.DNS, primeiro.pagina)
        assertEquals(Pagina.SITES, primeiro.voltar()?.pagina)
        assertEquals(Pagina.SENHA, primeiro.avancar().pagina)
        listOf(inicio, inicio.abrirAjustes()).forEach { origem ->
            assertEquals(origem.pagina, origem.abrirSites().abrirDns().avancar().pagina)
        }
    }
}

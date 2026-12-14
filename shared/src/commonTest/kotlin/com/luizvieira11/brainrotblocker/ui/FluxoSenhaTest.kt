package com.luizvieira11.brainrotblocker.ui

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class FluxoSenhaTest {

    private val inicio = fluxoInicial(primeiroUso = false)

    @Test
    fun `spec 4-1 primeiro uso passa pela senha e Agora nao vai ao Inicio`() {
        val quando = Fluxo(Pagina.QUANDO, primeiroUso = true)
        val senha = quando.avancar().avancar()
        assertEquals(Pagina.SENHA, senha.pagina)
        assertEquals(Pagina.INICIO, senha.avancar().pagina)
        assertFalse(senha.avancar().primeiroUso)
    }

    @Test
    fun `edicao fora do primeiro uso vai do Quando ao Inicio`() {
        assertEquals(Pagina.INICIO, inicio.editar().avancar().avancar().pagina)
    }

    @Test
    fun `RN-41 pedido de senha volta a tela que o abriu`() {
        listOf(inicio, inicio.abrirAjustes(), inicio.editar().avancar()).forEach { origem ->
            val pedido = origem.abrirPedido()
            assertEquals(Pagina.PEDIR_SENHA, pedido.pagina)
            assertEquals(origem.pagina, pedido.voltar()?.pagina)
        }
    }

    @Test
    fun `RN-44 esqueci volta ao pedido sem perder a origem`() {
        val esqueci = inicio.abrirAjustes().abrirPedido().abrirEsqueci()
        assertEquals(Pagina.ESQUECI, esqueci.pagina)
        val pedido = esqueci.voltar()!!
        assertEquals(Pagina.PEDIR_SENHA, pedido.pagina)
        assertEquals(Pagina.AJUSTES, pedido.voltar()?.pagina)
    }

    @Test
    fun `historico e senha voltam aos ajustes, senha no primeiro uso volta ao Quando`() {
        val ajustes = inicio.abrirAjustes()
        assertEquals(Pagina.HISTORICO, ajustes.abrirHistorico().pagina)
        assertEquals(Pagina.AJUSTES, ajustes.abrirHistorico().voltar()?.pagina)
        assertEquals(Pagina.AJUSTES, ajustes.abrirSenha().voltar()?.pagina)
        assertEquals(Pagina.QUANDO, Fluxo(Pagina.QUANDO, primeiroUso = true).avancar().voltar()?.pagina)
    }
}

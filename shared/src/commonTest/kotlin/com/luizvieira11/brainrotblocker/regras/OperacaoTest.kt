package com.luizvieira11.brainrotblocker.regras

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class OperacaoTest {

    private fun comSenha(op: Operacao) = pedeSenha(op, temSenha = true, liberadoAteTma = null, tma = 0)

    @Test
    fun `RN-41 sem senha nada pede senha`() {
        Operacao.entries.forEach { assertFalse(pedeSenha(it, false, null, 0), it.name) }
    }

    @Test
    fun `RN-41 com senha pedem salvar afrouxando, desligar admin, trocar ou remover senha`() {
        assertTrue(comSenha(Operacao.SALVAR_BLOQUEIO))
        assertTrue(comSenha(Operacao.DESLIGAR_ADMIN))
        assertTrue(comSenha(Operacao.SENHA))
    }

    @Test
    fun `RN-27 RN-41 pausar dentro da cota permitida nao pede senha`() = assertFalse(comSenha(Operacao.PAUSAR))

    @Test
    fun `RN-46 historico so abre com senha`() = assertTrue(comSenha(Operacao.HISTORICO))

    @Test
    fun `RN-41 Retomar, cancelar espera e ligar admin sao livres`() {
        assertFalse(comSenha(Operacao.RETOMAR))
        assertFalse(comSenha(Operacao.CANCELAR_ESPERA))
        assertFalse(comSenha(Operacao.LIGAR_ADMIN))
    }

    @Test
    fun `RN-16 desbloquear por deteccao quebrada nao pede senha mesmo com senha`() =
        assertFalse(comSenha(Operacao.DESBLOQUEAR_QUEBRADO))

    @Test
    fun `RN-42 sessao liberada dispensa a senha`() {
        val ate = liberarSessao(0)
        assertFalse(pedeSenha(Operacao.SALVAR_BLOQUEIO, true, ate, 1))
        assertTrue(pedeSenha(Operacao.SALVAR_BLOQUEIO, true, ate, SESSAO_MS))
    }

    @Test
    fun `RN-42 trocar ou remover a senha pede a senha mesmo com a sessao liberada`() {
        assertTrue(pedeSenha(Operacao.SENHA, true, liberarSessao(0), 1))
        assertFalse(pedeSenha(Operacao.SENHA, false, liberarSessao(0), 1))
    }
}

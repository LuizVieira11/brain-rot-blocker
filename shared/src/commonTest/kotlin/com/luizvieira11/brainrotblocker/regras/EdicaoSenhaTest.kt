package com.luizvieira11.brainrotblocker.regras

import com.luizvieira11.brainrotblocker.ui.rascunhoInicial
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** RN-10 e RN-41: só ligar mais é livre. */
class EdicaoSenhaTest {

    private val base = ConfigBloqueio(
        setOf(Recurso.YT_SHORTS, Recurso.IG_EXPLORAR),
        faixas = listOf(Faixa(480, 600, setOf(DiaSemana.SEG))),
    )

    private fun livre(depois: ConfigBloqueio, antes: ConfigBloqueio = base) =
        assertFalse(edicaoExigeSenha(antes, depois))

    private fun exige(depois: ConfigBloqueio, antes: ConfigBloqueio = base) =
        assertTrue(edicaoExigeSenha(antes, depois))

    @Test
    fun `RN-41 ligar chave e app inteiro sao livres`() {
        livre(base)
        livre(base.alternar(Recurso.IG_REELS))
        livre(base.alternar(Recurso.YT_APP))
    }

    @Test
    fun `RN-41 Explorar para Bloquear tudo e livre`() = livre(base.copy(modoExplorar = ModoExplorar.TUDO))

    @Test
    fun `RN-41 ligar Explorar com modo guardado TUDO e livre`() {
        val desligado = ConfigBloqueio(emptySet(), modoExplorar = ModoExplorar.TUDO)
        livre(desligado.alternar(Recurso.IG_EXPLORAR), antes = desligado)
    }

    @Test
    fun `RN-41 ligar a protecao e livre`() = livre(base, antes = base.copy(protecaoLigada = false))

    @Test
    fun `RN-41 desligar chave exige`() = exige(base.alternar(Recurso.YT_SHORTS))

    @Test
    fun `RN-41 desligar app inteiro exige`() {
        val inteiro = base.alternar(Recurso.YT_APP)
        exige(inteiro.alternar(Recurso.YT_APP), antes = inteiro)
    }

    @Test
    fun `RN-41 Explorar para So busca exige`() =
        exige(base, antes = base.copy(modoExplorar = ModoExplorar.TUDO))

    @Test
    fun `RN-41 trocar modo exige`() = exige(base.copy(modo = Modo.HORARIOS))

    @Test
    fun `RN-41 editar faixas exige`() = exige(base.copy(faixas = listOf(Faixa(480, 900, setOf(DiaSemana.SEG)))))

    @Test
    fun `RN-41 limite exige`() = exige(base.copy(limiteMin = 35))

    @Test
    fun `RN-41 dias exige`() = exige(base.copy(diasLimite = setOf(DiaSemana.SEG)))

    @Test
    fun `RN-41 desligar a protecao exige`() = exige(base.copy(protecaoLigada = false))

    @Test
    fun `RN-41 ligar chave numa config sem faixas nao pede senha`() {
        val antes = rascunhoInicial(ConfigBloqueio(setOf(Recurso.YT_SHORTS)), emptySet())
        livre(antes.alternar(Recurso.IG_REELS), antes = antes)
    }
}

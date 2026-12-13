package com.luizvieira11.brainrotblocker.regras

import com.luizvieira11.brainrotblocker.deteccao.ESPERA_CLIQUE_MS
import com.luizvieira11.brainrotblocker.deteccao.IG_CAMPO_BUSCA
import com.luizvieira11.brainrotblocker.deteccao.PRAZO_VISITA_MS
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ExplorarTest {

    private val recursos = RECURSOS_FIXOS + Recurso.IG_EXPLORAR
    private val tocar = Acao.Clicar(IG_CAMPO_BUSCA, Recurso.IG_EXPLORAR)
    private val sair = Acao.Voltar(Recurso.IG_EXPLORAR)

    private fun sessao() = Sessao(recursos)

    @Test
    fun `RN-10 na grade toca no campo de busca`() {
        assertEquals(tocar, sessao().ler(0, GRADE))
    }

    @Test
    fun `RN-10 grade sem o campo sai`() {
        assertEquals(sair, sessao().ler(0, GRADE_SEM_CAMPO))
    }

    @Test
    fun `RN-10 voltar da busca para a grade sai`() {
        val s = sessao()
        s.ler(0, GRADE)
        assertEquals(Acao.Nenhuma, s.ler(500, BUSCA))
        assertEquals(sair, s.ler(5_000, GRADE))
    }

    @Test
    fun `RN-10 logo depois do toque a grade ainda na tela espera`() {
        val s = sessao()
        s.ler(0, GRADE)
        assertEquals(Acao.Nenhuma, s.ler(ESPERA_CLIQUE_MS - 1, GRADE))
        assertEquals(sair, s.ler(ESPERA_CLIQUE_MS, GRADE))
    }

    @Test
    fun `RN-10 depois de sair a proxima visita toca de novo`() {
        val s = sessao()
        s.ler(0, GRADE)
        s.ler(5_000, GRADE)
        assertEquals(tocar, s.ler(20_000, GRADE))
    }

    @Test
    fun `RN-10 outra aba e volta toca de novo`() {
        val s = sessao()
        s.ler(0, GRADE)
        s.ler(2_000, FEED)
        assertEquals(tocar, s.ler(4_000, GRADE))
    }

    @Test
    fun `RN-10 passar pela aba Reels e voltar toca de novo`() {
        val s = sessao()
        s.ler(0, GRADE)
        assertEquals(Acao.Voltar(Recurso.IG_REELS), s.ler(2_000, ABA_REELS))
        assertEquals(tocar, s.ler(4_000, GRADE))
    }

    @Test
    fun `RN-10 a visita vale ate 10 minutos desde a ultima leitura`() {
        val s = sessao()
        s.ler(0, GRADE)
        s.ler(1_000, PERFIL)
        assertEquals(sair, s.ler(1_000 + PRAZO_VISITA_MS, GRADE))

        val t = sessao()
        t.ler(0, GRADE)
        t.ler(1_000, PERFIL)
        assertEquals(tocar, t.ler(1_001 + PRAZO_VISITA_MS, GRADE))
    }

    @Test
    fun `RN-10 busca e perfil aberto pela busca seguem liberados`() {
        val s = sessao()
        assertEquals(Acao.Nenhuma, s.ler(0, BUSCA))
        assertEquals(Acao.Nenhuma, s.ler(1_000, PERFIL))
    }

    @Test
    fun `RN-10 bloquear tudo sai ao entrar e nao toca na busca`() {
        val s = Sessao(recursos, ModoExplorar.TUDO)
        assertEquals(sair, s.ler(0, GRADE))
        assertEquals(Acao.Nenhuma, s.ler(1_000, BUSCA))
        assertEquals(sair, s.ler(10_000, GRADE))
    }

    @Test
    fun `RN-10 chave desligada libera a grade`() {
        ModoExplorar.entries.forEach {
            assertEquals(Acao.Nenhuma, Sessao(RECURSOS_FIXOS, it).ler(0, GRADE), it.name)
        }
    }

    @Test
    fun `RN-06 RN-10 grade insistente com so busca nunca vai ao inicio`() {
        val s = sessao()
        (0L..30_000L step INTERVALO_MINIMO_ACAO_MS).forEach { s.ler(it, GRADE) }
        assertTrue(sair in s.feitas)
        assertTrue(s.feitas.none { it is Acao.Inicio }, "${s.feitas}")
    }
}

package com.luizvieira11.brainrotblocker.regras

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TentativasTest {

    private val nova = EstadoSenha(hash = "h", sal = "s")

    /** Erra [vezes] vezes, cada uma logo depois do fim da espera anterior. */
    private fun errar(vezes: Int): Pair<EstadoSenha, Long> {
        var senha = nova
        var tma = 0L
        repeat(vezes) {
            tma = senha.esperaAteTma ?: tma
            senha = tentar(senha, false, tma)
        }
        return senha to tma
    }

    private fun esperaMin(erros: Int): Long? {
        val (senha, tma) = errar(erros)
        return senha.esperaAteTma?.let { (it - tma) / MINUTO_MS }
    }

    @Test
    fun `RN-43 erros 1 a 4 sem espera`() {
        assertEquals(listOf(3, 2, 1, null), (1..4).map { campoSenha(errar(it).first, 0).tentativasRestantes })
        (1..4).forEach {
            assertNull(esperaMin(it))
            assertTrue(campoSenha(errar(it).first, 0).habilitado)
        }
        assertEquals(4, errar(4).first.errosSeguidos)
    }

    @Test
    fun `RN-43 quinto erro espera 1 min e campo desabilitado`() {
        val (senha, tma) = errar(5)
        assertFalse(campoSenha(senha, tma).habilitado)
        assertEquals(60_000, campoSenha(senha, tma).esperaRestanteMs)
        assertFalse(campoSenha(senha, tma + 59_999).habilitado)
        assertTrue(campoSenha(senha, tma + 60_000).habilitado)
    }

    @Test
    fun `RN-43 sexto erro espera 2 min`() = assertEquals(2, esperaMin(6))

    @Test
    fun `RN-43 a espera dobra ate o teto de 60 min`() {
        assertEquals(listOf<Long?>(4, 8, 16, 32, 60, 60), (7..12).map { esperaMin(it) })
        assertEquals(60 * MINUTO_MS, esperaMs(40))
        assertEquals(60 * MINUTO_MS, esperaMs(1_000))
    }

    @Test
    fun `RN-43 tentativa durante a espera nao conta`() {
        val (senha, tma) = errar(5)
        assertTrue(emEspera(senha, tma + 1))
        assertEquals(senha, tentar(senha, false, tma + 1))
        assertEquals(senha, tentar(senha, true, tma + 1))
    }

    @Test
    fun `RN-43 acerto zera erros e espera`() {
        val (senha, _) = errar(6)
        assertEquals(nova, tentar(senha, true, senha.esperaAteTma!!))
    }

    @Test
    fun `RN-43 reinicio nao zera nem encurta`() {
        val tempo = EstadoTempo(tma = 1_000, ultimoElapsed = 1_000, bootCount = 1)
        var senha = nova
        repeat(5) { senha = tentar(senha, false, tempo.tma) }
        val lida = estadoSenhaDeMapa(senha.paraMapa())
        val depois = atualizarTma(tempo, 10_000, 2)
        assertEquals(5, lida.errosSeguidos)
        assertTrue(emEspera(lida, depois.tma))
        assertEquals(50_000, campoSenha(lida, depois.tma).esperaRestanteMs)
    }

    @Test
    fun `RN-43 contagem do campo`() {
        assertEquals("00:59", contagem(59_000))
        assertEquals("01:00", contagem(59_001))
        assertEquals("00:00", contagem(0))
    }
}

package com.luizvieira11.brainrotblocker.regras

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PausaCotaTest {

    private fun cota(cinco: Int = 1, quinze: Int = 1, trinta: Int = 1, semLimite: Boolean = false) =
        CotaPausas(mapOf(5 to cinco, 15 to quinze, 30 to trinta), semLimite)

    /** Pausa e retoma; falha se for negada. */
    private fun usar(tempo: EstadoTempo, minutos: Int, cota: CotaPausas, hoje: Long = 1): EstadoTempo =
        retomar(assertNotNull(pausar(tempo, minutos, hoje, cota), "pausa de $minutos"))

    @Test
    fun `RN-27 o padrao e uma pausa de cada duracao`() {
        assertEquals(cota(), CotaPausas())
        assertEquals(cota().porDuracao, pausasRestantes(EstadoTempo(), 1))
    }

    @Test
    fun `RN-27 vale a quantidade de cada duracao`() {
        val minha = cota(cinco = 2, quinze = 0)
        assertNull(pausar(EstadoTempo(), 15, 1, minha))
        val tempo = usar(usar(usar(EstadoTempo(), 5, minha), 5, minha), 30, minha)
        assertNull(pausar(tempo, 5, 1, minha))
        assertNull(pausar(tempo, 30, 1, minha))
        assertEquals(3, tempo.pausasHoje)
        assertEquals(mapOf(5 to 2, 30 to 1), tempo.pausasPorDuracao)
    }

    @Test
    fun `RN-27 todas em zero desligam as pausas`() {
        val zeradas = cota(0, 0, 0)
        assertTrue(pausasDesligadas(zeradas))
        assertFalse(pausasDesligadas(cota()))
        assertFalse(pausasDesligadas(cota(0, 0, 0, semLimite = true)))
        DURACOES_PAUSA_MIN.forEach { assertNull(pausar(EstadoTempo(), it, 1, zeradas), "$it") }
    }

    @Test
    fun `RN-27 sem limite nao nega`() {
        val livre = cota(0, 0, 0, semLimite = true)
        var tempo = EstadoTempo()
        repeat(20) { tempo = usar(tempo, 15, livre) }
        assertEquals(20, tempo.pausasHoje)
        assertNull(pausasRestantes(tempo, 1, livre))
    }

    @Test
    fun `RN-27 mudar a configuracao nao zera o usado`() {
        val tempo = usar(EstadoTempo(), 5, cota())
        assertEquals(mapOf(5 to 2, 15 to 1, 30 to 1), pausasRestantes(tempo, 1, cota(cinco = 3)))
        assertNull(pausar(usar(tempo, 30, cota(semLimite = true)), 30, 1, cota()))
    }

    @Test
    fun `RN-27 diminuir abaixo do usado deixa zero restante`() {
        val tres = cota(cinco = 3)
        val tempo = usar(usar(EstadoTempo(), 5, tres), 5, tres)
        assertEquals(0, pausasRestantes(tempo, 1, cota())?.get(5))
        assertNull(pausar(tempo, 5, 1, cota()))
    }

    @Test
    fun `RN-27 dia novo libera e data que volta nao renova`() {
        val duas = cota(cinco = 2)
        val tempo = usar(usar(EstadoTempo(), 5, duas), 5, duas)
        assertNull(pausar(tempo, 5, 0, duas))
        assertEquals(0, pausasRestantes(tempo, 0, duas)?.get(5))
        assertEquals(2, pausasRestantes(tempo, 2, duas)?.get(5))
        val amanha = usar(tempo, 5, duas, hoje = 2)
        assertEquals(1, amanha.pausasHoje)
        assertEquals(mapOf(5 to 1), amanha.pausasPorDuracao)
    }

    @Test
    fun `RN-27 de 0 a 5 pausas por duracao`() {
        assertTrue(cotaValida(cota(0, 5, 3)))
        assertFalse(cotaValida(cota(cinco = 6)))
        assertFalse(cotaValida(cota(trinta = -1)))
        assertFalse(cotaValida(CotaPausas(mapOf(5 to 1, 15 to 1))))
        assertFalse(cotaValida(CotaPausas(cota().porDuracao + (60 to 1))))
    }

    @Test
    fun `RN-27 RN-41 aumentar ou ligar sem limite exige senha e diminuir nao`() {
        assertTrue(pausasExigemSenha(cota(), cota(cinco = 2)))
        assertTrue(pausasExigemSenha(cota(), cota(cinco = 0, quinze = 2)))
        assertTrue(pausasExigemSenha(cota(), cota(semLimite = true)))
        assertFalse(pausasExigemSenha(cota(), cota()))
        assertFalse(pausasExigemSenha(cota(), cota(cinco = 0)))
        assertFalse(pausasExigemSenha(cota(semLimite = true), cota(5, 5, 5)))
        assertFalse(pausasExigemSenha(cota(semLimite = true), cota(semLimite = true)))
    }

    @Test
    fun `RN-33 o uso por duracao vai e volta`() {
        val tempo = EstadoTempo(pausasHoje = 3, pausasPorDuracao = mapOf(5 to 2, 30 to 1), diaPausas = 6)
        assertFalse("pausasPorDuracao15" in tempo.paraMapa())
        assertEquals(tempo, estadoTempoDeMapa(tempo.paraMapa()))
    }
}

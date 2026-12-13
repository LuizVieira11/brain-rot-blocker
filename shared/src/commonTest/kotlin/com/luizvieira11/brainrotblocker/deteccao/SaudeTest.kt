package com.luizvieira11.brainrotblocker.deteccao

import com.luizvieira11.brainrotblocker.regras.Recurso
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SaudeTest {

    private val minuto = 60_000L

    /** Uma sessão: leituras de 5 em 5 s de [inicio] a [inicio] + [duracao]. */
    private fun sessao(saude: Saude, inicio: Long, duracao: Long, versao: Long = 1, reconhecida: Boolean = false): Saude {
        var atual = saude
        var anterior: Long? = null
        for (tma in inicio..inicio + duracao step 5_000L) {
            atual = observarSaude(atual, versao, reconhecida, tma, anterior)
            anterior = tma
        }
        return atual
    }

    private val quebrada = sessao(sessao(Saude(), 0, 2 * minuto), 10 * minuto, minuto)

    @Test
    fun `RN-13 3 min em 2 sessoes sem tela conhecida marcam`() {
        assertTrue(quebrada.quebrada)
        assertEquals(3 * minuto to 2, quebrada.tmaSemReconhecer to quebrada.sessoesSemReconhecer)
    }

    @Test
    fun `RN-13 falta tempo ou falta a segunda sessao`() {
        assertFalse(sessao(sessao(Saude(), 0, 2 * minuto), 10 * minuto, minuto - 5_000).quebrada)
        val umaSo = sessao(Saude(), 0, 10 * minuto)
        assertFalse(umaSo.quebrada)
        assertEquals(1, umaSo.sessoesSemReconhecer)
    }

    @Test
    fun `RN-13 intervalo de 30 s soma e de 31 s abre outra sessao sem somar`() {
        val inicio = observarSaude(Saude(), 1, false, 0, null)
        val junto = observarSaude(inicio, 1, false, 30_000, 0)
        assertEquals(30_000L to 1, junto.tmaSemReconhecer to junto.sessoesSemReconhecer)
        val separado = observarSaude(inicio, 1, false, 31_000, 0)
        assertEquals(0L to 2, separado.tmaSemReconhecer to separado.sessoesSemReconhecer)
    }

    @Test
    fun `RN-13 tela reconhecida desmarca e desarma ate a proxima versao`() {
        val vista = observarSaude(quebrada, 1, true, 20 * minuto, null)
        assertFalse(vista.quebrada)
        assertFalse(vista.armada)
        assertEquals(20 * minuto, vista.tmaUltimaTelaReconhecida)
        // Só conversas depois de já reconhecida: não marca.
        val depois = sessao(sessao(vista, 30 * minuto, 10 * minuto), 60 * minuto, 10 * minuto)
        assertEquals(vista, depois)
        assertTrue(sessao(sessao(depois, 90 * minuto, 2 * minuto), 99 * minuto, minuto, versao = 1) == vista)
    }

    @Test
    fun `RN-13 versao nova rearma`() {
        val vista = sessao(Saude(), 0, minuto, reconhecida = true)
        val nova = sessao(sessao(vista, 10 * minuto, 2 * minuto, versao = 2), 20 * minuto, minuto, versao = 2)
        assertTrue(nova.quebrada)
        assertEquals(2, nova.versionCode)
        val outra = observarSaude(nova, 3, false, 30 * minuto, null)
        assertEquals(Triple(true, false, 0L), Triple(outra.armada, outra.quebrada, outra.tmaSemReconhecer))
    }

    @Test
    fun `RN-13 um aviso por versao`() {
        assertTrue(deveAvisar(quebrada))
        val avisada = quebrada.copy(avisado = true)
        assertFalse(deveAvisar(sessao(avisada, 30 * minuto, 10 * minuto)))
        val nova = sessao(sessao(avisada, 60 * minuto, 2 * minuto, versao = 2), 90 * minuto, minuto, versao = 2)
        assertTrue(deveAvisar(nova))
        assertFalse(deveAvisar(Saude()))
    }

    @Test
    fun `RN-13 so YouTube e Instagram sem app inteiro`() {
        val recursos = setOf(Recurso.YT_SHORTS, Recurso.IG_REELS, Recurso.TIKTOK_APP)
        assertTrue(monitoraSaude(recursos, AppAlvo.YOUTUBE))
        assertTrue(monitoraSaude(recursos, AppAlvo.INSTAGRAM))
        assertFalse(monitoraSaude(recursos, AppAlvo.TIKTOK))
        assertFalse(monitoraSaude(recursos + Recurso.YT_APP, AppAlvo.YOUTUBE))
        assertFalse(monitoraSaude(recursos + Recurso.IG_APP, AppAlvo.INSTAGRAM))
        assertFalse(monitoraSaude(setOf(Recurso.YT_SHORTS), AppAlvo.INSTAGRAM))
    }

    @Test
    fun `RN-16 desbloqueia so as chaves do app marcado`() {
        val recursos = setOf(Recurso.TIKTOK_APP, Recurso.YT_SHORTS, Recurso.IG_REELS, Recurso.IG_EXPLORAR)
        val saude = mapOf(AppAlvo.INSTAGRAM to quebrada)
        assertEquals(
            setOf(Recurso.TIKTOK_APP, Recurso.YT_SHORTS),
            desbloquearQuebrado(recursos, saude, AppAlvo.INSTAGRAM),
        )
        // App sem a marca não tem a oferta, mesmo com outro marcado.
        assertEquals(recursos, desbloquearQuebrado(recursos, saude, AppAlvo.YOUTUBE))
        assertEquals(recursos, desbloquearQuebrado(recursos, mapOf(AppAlvo.INSTAGRAM to Saude()), AppAlvo.INSTAGRAM))
    }

    // App inteiro não depende da detecção: uma marca antiga não pode desligá-lo sem senha.
    @Test
    fun `RN-16 marca antiga nao desbloqueia app inteiro`() {
        val recursos = setOf(Recurso.IG_APP, Recurso.IG_REELS, Recurso.TIKTOK_APP)
        assertEquals(recursos, desbloquearQuebrado(recursos, mapOf(AppAlvo.INSTAGRAM to quebrada), AppAlvo.INSTAGRAM))
    }

    @Test
    fun `RN-33 saude vai e volta`() {
        val saude = mapOf(AppAlvo.INSTAGRAM to quebrada.copy(avisado = true), AppAlvo.YOUTUBE to Saude(versionCode = 7))
        assertEquals(saude, saudeDeMapa(saudeParaMapa(saude)))
        assertEquals(emptyMap(), saudeDeMapa(emptyMap()))
    }
}

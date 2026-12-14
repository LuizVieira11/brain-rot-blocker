package com.luizvieira11.brainrotblocker.regras

import com.luizvieira11.brainrotblocker.deteccao.AppAlvo
import com.luizvieira11.brainrotblocker.sites.EstadoDns
import com.luizvieira11.brainrotblocker.sites.EstadoSites
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class StatusSitesTest {

    private fun problema(
        dns: EstadoDns,
        sites: EstadoSites = EstadoSites(),
        metodo: MetodoSites = MetodoSites.DNS_PRIVADO,
        navegadores: Boolean = false,
    ) = problemaSites(metodo, dns, sites, navegadores)

    @Test
    fun `RN-63 ordem dos problemas com sites`() {
        val sites = Problema.Sites(navegadores = true)
        assertEquals(
            listOf(Problema.Acessibilidade, Problema.Quebrada(AppAlvo.INSTAGRAM), sites, Problema.Bateria),
            problemas(false, listOf(AppAlvo.INSTAGRAM), true, sites),
        )
    }

    @Test
    fun `RN-63 DNS nao verificado e problema, VERIFICADO e metodo NENHUM nao`() {
        listOf(EstadoDns.OUTRO_HOST, EstadoDns.AUTOMATICO, EstadoDns.DESLIGADO).forEach {
            assertEquals(Problema.Sites(false), problema(it), it.name)
            assertNull(problema(it, metodo = MetodoSites.NENHUM), it.name)
        }
        assertNull(problema(EstadoDns.VERIFICADO))
    }

    @Test
    fun `RN-63 SEM_REDE mantem o ultimo estado`() {
        assertNull(problema(EstadoDns.SEM_REDE, EstadoSites(jaFuncionou = true)))
        assertEquals(
            Problema.Sites(false),
            problema(EstadoDns.SEM_REDE, EstadoSites(jaFuncionou = true, desligadoPorFora = true)),
        )
    }

    @Test
    fun `RN-63 RN-58 aviso indica navegadores bloqueados so com a RN-58 ativa`() {
        assertEquals(Problema.Sites(true), problema(EstadoDns.DESLIGADO, navegadores = true))
        assertEquals(Problema.Sites(false), problema(EstadoDns.DESLIGADO, navegadores = false))
    }

    @Test
    fun `RN-63 sites desligados deixam a protecao parcial`() {
        val lista = problemas(true, emptyList(), false, problema(EstadoDns.DESLIGADO))
        assertEquals(listOf<Problema>(Problema.Sites(false)), lista)
        assertEquals(EstadoGeral.PARCIAL, estadoGeral(lista))
    }
}

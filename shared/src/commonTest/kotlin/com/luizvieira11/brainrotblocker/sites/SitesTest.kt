package com.luizvieira11.brainrotblocker.sites

import com.luizvieira11.brainrotblocker.regras.MINUTO_MS
import com.luizvieira11.brainrotblocker.regras.MetodoSites
import com.luizvieira11.brainrotblocker.regras.TipoEvento
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SitesTest {

    private val esperado = "adult-filter-dns.cleanbrowsing.org"
    private val funcionando = EstadoSites(jaFuncionou = true)
    private val caidos = listOf(EstadoDns.OUTRO_HOST, EstadoDns.AUTOMATICO, EstadoDns.DESLIGADO)

    private fun ipv4(ip: String) = ip.split(".").let { p -> p.size == 4 && p.all { (it.toIntOrNull() ?: -1) in 0..255 } }

    private fun ipv6(ip: String) =
        ':' in ip && ip.split(":").size in 3..8 && ip.split(":").all { Regex("[0-9a-fA-F]{0,4}").matches(it) }

    @Test
    fun `RN-51 todo provedor tem id unico, hostname e IPs validos`() {
        assertEquals(4, PROVEDORES.size)
        assertEquals(PROVEDORES.size, PROVEDORES.map { it.id }.toSet().size)
        PROVEDORES.forEach { p ->
            assertTrue(Regex("([a-z0-9-]+\\.)+[a-z]{2,}").matches(p.hostname), p.hostname)
            assertTrue(p.ips.size >= 2, p.id)
            p.ips.forEach { assertTrue(ipv4(it) || ipv6(it), it) }
        }
    }

    @Test
    fun `RN-51 padrao e CleanBrowsing Adult e id desconhecido cai no padrao`() {
        assertEquals(esperado, provedor(PROVEDOR_PADRAO).hostname)
        assertEquals("cleanbrowsing-adult", provedor("lixo").id)
        assertEquals("family.cloudflare-dns.com", provedor("cloudflare-families").hostname)
        assertEquals("family.adguard-dns.com", provedor("adguard-family").hostname)
        assertEquals("family-filter-dns.cleanbrowsing.org", provedor("cleanbrowsing-family").hostname)
    }

    @Test
    fun `RN-52 cada estado a partir das entradas`() {
        fun estado(ativo: Boolean, nome: String?, temRede: Boolean = true) =
            estadoDnsPrivado(ativo, nome, esperado, temRede)
        assertEquals(EstadoDns.VERIFICADO, estado(true, esperado))
        assertEquals(EstadoDns.OUTRO_HOST, estado(true, "dns.google"))
        assertEquals(EstadoDns.AUTOMATICO, estado(true, null))
        assertEquals(EstadoDns.DESLIGADO, estado(false, null))
        assertEquals(EstadoDns.DESLIGADO, estado(false, esperado))
        assertEquals(EstadoDns.SEM_REDE, estado(true, esperado, temRede = false))
        assertEquals(EstadoDns.SEM_REDE, estado(false, null, temRede = false))
    }

    @Test
    fun `RN-52 comparacao do hostname sem diferenciar maiusculas`() {
        assertEquals(EstadoDns.VERIFICADO, estadoDnsPrivado(true, esperado.uppercase(), esperado, true))
    }

    @Test
    fun `RN-53 VERIFICADO para OUTRO_HOST, AUTOMATICO ou DESLIGADO notifica`() {
        caidos.forEach {
            assertEquals(
                EstadoSites(jaFuncionou = true, desligadoPorFora = true, avisoTma = 5_000L) to true,
                observarDns(funcionando, it, 5_000),
                it.name,
            )
        }
    }

    @Test
    fun `RN-53 duas quedas em 1 min notificam uma vez e depois de 1 min notifica de novo`() {
        fun religar(estado: EstadoSites) = observarDns(estado, EstadoDns.VERIFICADO, 0).first
        val (primeira, avisou) = observarDns(funcionando, EstadoDns.DESLIGADO, 1_000)
        assertTrue(avisou)
        val (segunda, avisouDeNovo) = observarDns(religar(primeira), EstadoDns.DESLIGADO, 1_000 + MINUTO_MS - 1)
        assertFalse(avisouDeNovo)
        assertEquals(1_000L, segunda.avisoTma)
        assertTrue(segunda.desligadoPorFora)
        val (terceira, avisouDepois) = observarDns(religar(segunda), EstadoDns.DESLIGADO, 1_000 + MINUTO_MS)
        assertTrue(avisouDepois)
        assertEquals(1_000 + MINUTO_MS, terceira.avisoTma)
    }

    @Test
    fun `RN-53 RN-58 podeNotificarSites respeita cooldown de 1 min`() {
        val (semAviso, pode1) = podeNotificarSites(EstadoSites(jaFuncionou = true, desligadoPorFora = true), 1_000L)
        assertTrue(pode1)
        assertEquals(1_000L, semAviso.avisoTma)

        val (cedo, pode2) = podeNotificarSites(semAviso, 1_000L + MINUTO_MS - 1)
        assertFalse(pode2)
        assertEquals(1_000L, cedo.avisoTma)

        val (liberado, pode3) = podeNotificarSites(semAviso, 1_000L + MINUTO_MS)
        assertTrue(pode3)
        assertEquals(1_000L + MINUTO_MS, liberado.avisoTma)
    }

    @Test
    fun `RN-53 RN-58 SEM_REDE nao muda o estado anterior`() {
        val desligado = observarDns(funcionando, EstadoDns.DESLIGADO, 1_000).first
        assertTrue(desligado.desligadoPorFora)
        listOf(EstadoSites(), funcionando, desligado).forEach {
            assertEquals(it to false, observarDns(it, EstadoDns.SEM_REDE, 9_000))
        }
    }

    @Test
    fun `RN-53 RN-58 sem ter funcionado nada marca nem notifica`() {
        assertEquals(funcionando, observarDns(EstadoSites(), EstadoDns.VERIFICADO, 0).first)
        caidos.forEach { assertEquals(EstadoSites() to false, observarDns(EstadoSites(), it, 1_000), it.name) }
    }

    @Test
    fun `RN-58 religar desfaz o desligado por fora`() {
        val desligado = observarDns(funcionando, EstadoDns.OUTRO_HOST, 1_000).first
        assertTrue(desligado.desligadoPorFora)
        val (religado, avisa) = observarDns(desligado, EstadoDns.VERIFICADO, 2_000)
        assertFalse(religado.desligadoPorFora)
        assertTrue(religado.jaFuncionou)
        assertFalse(avisa)
    }

    @Test
    fun `RN-33 ida e volta do estado dos sites e texto malformado vale o padrao`() {
        val cheio = EstadoSites(jaFuncionou = true, desligadoPorFora = true, avisoTma = 123L)
        assertEquals(cheio, estadoSitesDeMapa(cheio.paraMapa()))
        assertEquals(EstadoSites(), estadoSitesDeMapa(EstadoSites().paraMapa()))
        assertEquals(EstadoSites(), estadoSitesDeMapa(emptyMap()))
        assertEquals(
            EstadoSites(),
            estadoSitesDeMapa(mapOf("jaFuncionou" to "sim", "desligadoPorFora" to "", "avisoTma" to "x")),
        )
    }

    @Test
    fun `RN-59 lista de navegadores nunca tem o proprio app e nao repete`() {
        assertEquals(setOf("a.b", "c.d"), navegadores(listOf("a.b", "eu", "c.d", "a.b"), "eu"))
    }

    @Test
    fun `RN-46 RN-53 queda do DNS registra o evento e com senha os navegadores bloqueados`() {
        val caiu = funcionando.copy(desligadoPorFora = true)
        fun eventos(antes: EstadoSites, depois: EstadoSites, temSenha: Boolean) =
            eventosSites(antes, depois, temSenha, MetodoSites.DNS_PRIVADO)
        assertEquals(
            listOf(TipoEvento.DNS_DESLIGADO, TipoEvento.NAVEGADORES_BLOQUEADOS),
            eventos(funcionando, caiu, true),
        )
        assertEquals(listOf(TipoEvento.DNS_DESLIGADO), eventos(funcionando, caiu, false))
        assertEquals(emptyList(), eventos(caiu, caiu, true))
        assertEquals(emptyList(), eventos(caiu, funcionando, true))
    }
}

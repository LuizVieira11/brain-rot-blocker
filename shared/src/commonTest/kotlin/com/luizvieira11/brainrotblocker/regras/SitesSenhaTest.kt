package com.luizvieira11.brainrotblocker.regras

import com.luizvieira11.brainrotblocker.sites.PROVEDOR_PADRAO
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SitesSenhaTest {

    private val nenhum = ConfigBloqueio(setOf(Recurso.YT_SHORTS))
    private val dns = nenhum.copy(metodoSites = MetodoSites.DNS_PRIVADO)

    @Test
    fun `RN-50 um metodo por vez, padrao NENHUM e ida e volta na config`() {
        assertEquals(MetodoSites.NENHUM, nenhum.metodoSites)
        assertEquals(PROVEDOR_PADRAO, nenhum.provedorId)
        val escolhida = dns.copy(provedorId = "adguard-family")
        assertEquals(escolhida, configDeMapa(escolhida.paraMapa()))
        assertEquals("DNS_PRIVADO", escolhida.paraMapa()["metodoSites"])
        val antiga = escolhida.paraMapa() - "metodoSites" - "provedorId"
        assertEquals(nenhum, configDeMapa(antiga))
        val invalida = escolhida.paraMapa() + ("metodoSites" to "PROXY") + ("provedorId" to "lixo")
        assertEquals(nenhum, configDeMapa(invalida))
    }

    @Test
    fun `RN-50 RN-41 com metodo ligado trocar metodo ou provedor exige senha`() {
        assertTrue(sitesExigemSenha(dns, nenhum))
        assertTrue(sitesExigemSenha(dns, dns.copy(metodoSites = MetodoSites.VPN_LOCAL)))
        assertTrue(sitesExigemSenha(dns, dns.copy(provedorId = "adguard-family")))
        assertTrue(Operacao.SITES.exigeSenha)
    }

    @Test
    fun `RN-41 P-01 ligar o DNS a partir de NENHUM e livre`() {
        assertTrue(sitesMudaram(nenhum, dns))
        assertFalse(sitesExigemSenha(nenhum, dns.copy(provedorId = "adguard-family")))
    }

    @Test
    fun `RN-41 sem mudanca nao exige senha`() {
        assertTrue(sitesMudaram(dns, nenhum))
        assertFalse(sitesMudaram(dns, dns.copy(recursos = emptySet())))
        assertFalse(sitesExigemSenha(dns, dns))
        assertFalse(sitesExigemSenha(nenhum, nenhum))
    }
}

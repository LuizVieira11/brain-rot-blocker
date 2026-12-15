package com.luizvieira11.brainrotblocker.sites

import com.luizvieira11.brainrotblocker.regras.MINUTO_MS
import com.luizvieira11.brainrotblocker.regras.MetodoSites
import com.luizvieira11.brainrotblocker.regras.Operacao
import com.luizvieira11.brainrotblocker.regras.TipoEvento
import com.luizvieira11.brainrotblocker.regras.navegadoresBloqueados
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class VpnEstadoTest {
    @Test
    fun `RN-56 observarVpn ativa marca jaFuncionou e limpa desligadoPorFora`() {
        val antes = EstadoSites(jaFuncionou = false, desligadoPorFora = true)
        val (depois, avisa) = observarVpn(antes, ativa = true, tma = 1_000L)
        assertTrue(depois.jaFuncionou)
        assertFalse(depois.desligadoPorFora)
        assertFalse(avisa)
    }

    @Test
    fun `RN-56 RN-58 queda da VPN apos funcionar marca desligadoPorFora e notifica no maximo uma vez por minuto`() {
        val (ligado, _) = observarVpn(EstadoSites(), ativa = true, tma = 1_000L)
        val (caido1, avisa1) = observarVpn(ligado, ativa = false, tma = 2_000L)
        assertTrue(caido1.desligadoPorFora)
        assertTrue(avisa1)

        // Já estava desligadoPorFora: não reavisa
        val (caido2, avisa2) = observarVpn(caido1, ativa = false, tma = 3_000L)
        assertFalse(avisa2)
        assertEquals(caido1, caido2)

        // Religa e cai antes de 1 min: não reavisa
        val (religado, _) = observarVpn(caido1, ativa = true, tma = 10_000L)
        val (caido3, avisa3) = observarVpn(religado, ativa = false, tma = 20_000L)
        assertTrue(caido3.desligadoPorFora)
        assertFalse(avisa3)

        // Religa e cai depois de 1 min: avisa
        val (religado2, _) = observarVpn(caido3, ativa = true, tma = MINUTO_MS + 3_000L)
        val (_, avisa4) = observarVpn(religado2, ativa = false, tma = MINUTO_MS + 4_000L)
        assertTrue(avisa4)
    }

    @Test
    fun `RN-56 RN-58 conflito DNS estrito com VPN ativa marca e libera ao desligar DNS`() {
        val (ligado, _) = observarVpn(EstadoSites(), ativa = true, tma = 1_000L)
        val (conflito, avisa) = observarVpn(ligado, ativa = false, tma = 2_000L)
        assertTrue(conflito.desligadoPorFora)
        assertTrue(avisa)

        val (resolvido, avisaDepois) = observarVpn(conflito, ativa = true, tma = 3_000L)
        assertFalse(resolvido.desligadoPorFora)
        assertFalse(avisaDepois)
    }

    @Test
    fun `RN-58 vpnDesligadaPeloApp zera EstadoSites sem ativar bloqueio de navegadores`() {
        val antes = EstadoSites(jaFuncionou = true, desligadoPorFora = false, avisoTma = 500L)
        val depois = vpnDesligadaPeloApp(antes)
        assertFalse(depois.jaFuncionou)
        assertFalse(depois.desligadoPorFora)
        assertFalse(navegadoresBloqueados(temSenha = true, metodo = MetodoSites.VPN_LOCAL, sites = depois))
    }

    @Test
    fun `eventosSites emite VPN_DERRUBADA quando metodo e VPN_LOCAL`() {
        val antes = EstadoSites(jaFuncionou = true, desligadoPorFora = false)
        val depois = EstadoSites(jaFuncionou = true, desligadoPorFora = true)
        val eventos = eventosSites(antes, depois, temSenha = true, metodo = MetodoSites.VPN_LOCAL)
        assertEquals(listOf(TipoEvento.VPN_DERRUBADA, TipoEvento.NAVEGADORES_BLOQUEADOS), eventos)
    }

    @Test
    fun `dnsEstritoConflitaComVpn detecta apenas DNS privado em modo estrito com rede`() {
        assertTrue(dnsEstritoConflitaComVpn(LeituraDns(ativo = true, nome = "dns.google", temRede = true)))
        assertFalse(dnsEstritoConflitaComVpn(LeituraDns(ativo = true, nome = null, temRede = true)))
        assertFalse(dnsEstritoConflitaComVpn(LeituraDns(ativo = false, nome = null, temRede = true)))
        assertFalse(dnsEstritoConflitaComVpn(LeituraDns(ativo = true, nome = "dns.google", temRede = false)))
    }

    @Test
    fun `operacoes de senha da VPN seguem RN-41`() {
        assertTrue(Operacao.DESLIGAR_VPN.exigeSenha)
        assertTrue(Operacao.REMOVER_SITE.exigeSenha)
        assertFalse(Operacao.RELIGAR_VPN.exigeSenha)
    }
}

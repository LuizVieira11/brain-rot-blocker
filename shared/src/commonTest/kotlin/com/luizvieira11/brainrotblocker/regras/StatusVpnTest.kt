package com.luizvieira11.brainrotblocker.regras

import com.luizvieira11.brainrotblocker.sites.EstadoDns
import com.luizvieira11.brainrotblocker.sites.EstadoSites
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class StatusVpnTest {
    @Test
    fun `RN-63 problemaSites para VPN_LOCAL retorna problema quando inativa e null quando ativa`() {
        assertNull(
            problemaSites(
                metodo = MetodoSites.VPN_LOCAL,
                dns = EstadoDns.DESLIGADO,
                sites = EstadoSites(jaFuncionou = true),
                navegadores = false,
                vpnAtiva = true,
            ),
        )
        assertEquals(
            Problema.Sites(navegadores = true, metodo = MetodoSites.VPN_LOCAL),
            problemaSites(
                metodo = MetodoSites.VPN_LOCAL,
                dns = EstadoDns.DESLIGADO,
                sites = EstadoSites(jaFuncionou = true, desligadoPorFora = true),
                navegadores = true,
                vpnAtiva = false,
            ),
        )
        assertEquals(
            Problema.Sites(navegadores = true, metodo = MetodoSites.VPN_LOCAL, conflitoDns = true),
            problemaSites(
                metodo = MetodoSites.VPN_LOCAL,
                dns = EstadoDns.OUTRO_HOST,
                sites = EstadoSites(jaFuncionou = true, desligadoPorFora = true),
                navegadores = true,
                vpnAtiva = true,
                conflitoDns = true,
            ),
        )
    }
}

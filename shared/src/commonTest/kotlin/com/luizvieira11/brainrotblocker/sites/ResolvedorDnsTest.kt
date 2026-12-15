package com.luizvieira11.brainrotblocker.sites

import kotlin.test.Test
import kotlin.test.assertEquals

class ResolvedorDnsTest {
    @Test
    fun `RN-55 lista pessoal retorna NXDOMAIN sem chamar upstream mesmo com cache`() {
        var agora = 1_000L
        val cache = CacheDns()
        val cachedResp = DnsPacoteTest.construirRespostaDns(id = 0x0001, dominio = "sub.example.com", ttls = listOf(120))
        cache.guardar("sub.example.com", 1, 1, cachedResp, ttlSegundos = 120, agoraMs = agora)

        var chamadasUpstream = 0
        val resolvedor = ResolvedorDns(cache = cache, agoraMs = { agora })
        val consulta = DnsPacoteTest.construirConsultaDns(id = 0x4455, dominio = "sub.example.com")

        val resposta = resolvedor.resolver(
            consultaDns = consulta,
            listaPessoal = listOf("example.com"),
            upstream = {
                chamadasUpstream++
                null
            },
        )

        assertEquals(0, chamadasUpstream)
        assertEquals(0x44, resposta[0].toInt() and 0xFF)
        assertEquals(0x55, resposta[1].toInt() and 0xFF)
        assertEquals(RCODE_NXDOMAIN, resposta[3].toInt() and 0x0F)
    }

    @Test
    fun `RN-55 cache hit dentro do TTL ajusta ID e nao chama upstream`() {
        var agora = 1_000L
        val resolvedor = ResolvedorDns(agoraMs = { agora })
        var chamadasUpstream = 0
        val upstream = EncaminhadorDoT { req ->
            chamadasUpstream++
            DnsPacoteTest.construirRespostaDns(
                id = ((req[0].toInt() and 0xFF) shl 8) or (req[1].toInt() and 0xFF),
                dominio = "example.org",
                ttls = listOf(60),
            )
        }

        val c1 = DnsPacoteTest.construirConsultaDns(id = 0x1111, dominio = "example.org")
        resolvedor.resolver(c1, emptyList(), upstream)
        assertEquals(1, chamadasUpstream)

        agora += 30_000L
        val c2 = DnsPacoteTest.construirConsultaDns(id = 0x2222, dominio = "example.org")
        val r2 = resolvedor.resolver(c2, emptyList(), upstream)
        assertEquals(1, chamadasUpstream)
        assertEquals(0x22, r2[0].toInt() and 0xFF)
        assertEquals(0x22, r2[1].toInt() and 0xFF)
    }

    @Test
    fun `RN-55 cache expirado ou TTL zero consulta upstream novamente`() {
        var agora = 1_000L
        val resolvedor = ResolvedorDns(agoraMs = { agora })
        var chamadasUpstream = 0
        val upstream = EncaminhadorDoT { req ->
            chamadasUpstream++
            DnsPacoteTest.construirRespostaDns(
                id = ((req[0].toInt() and 0xFF) shl 8) or (req[1].toInt() and 0xFF),
                dominio = "ttlzero.org",
                ttls = listOf(0),
            )
        }

        val c1 = DnsPacoteTest.construirConsultaDns(id = 0x1001, dominio = "ttlzero.org")
        resolvedor.resolver(c1, emptyList(), upstream)
        agora += 100L
        resolvedor.resolver(c1, emptyList(), upstream)
        assertEquals(2, chamadasUpstream)
    }

    @Test
    fun `RN-55 timeout ou falha de DoT retorna SERVFAIL sem fallback em texto aberto`() {
        val resolvedor = ResolvedorDns(agoraMs = { 1_000L })
        val consulta = DnsPacoteTest.construirConsultaDns(id = 0x7788, dominio = "example.net")

        val resposta = resolvedor.resolver(
            consultaDns = consulta,
            listaPessoal = emptyList(),
            upstream = { null },
        )

        assertEquals(0x77, resposta[0].toInt() and 0xFF)
        assertEquals(0x88, resposta[1].toInt() and 0xFF)
        assertEquals(RCODE_SERVFAIL, resposta[3].toInt() and 0x0F)
    }
}

package com.luizvieira11.brainrotblocker.sites

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class CacheDnsTest {
    @Test
    fun `RN-55 retorna entrada dentro do TTL e expira ao vencer`() {
        val cache = CacheDns()
        val resposta = byteArrayOf(1, 2, 3, 4)
        cache.guardar("Example.COM", 1, 1, resposta, ttlSegundos = 10, agoraMs = 1_000L)

        val hit = cache.buscar("example.com", 1, 1, agoraMs = 10_999L)
        assertNotNull(hit)
        assertContentEquals(resposta, hit)

        val expirado = cache.buscar("example.com", 1, 1, agoraMs = 11_000L)
        assertNull(expirado)
    }

    @Test
    fun `nao armazena entrada com TTL zero ou negativo`() {
        val cache = CacheDns()
        cache.guardar("example.com", 1, 1, byteArrayOf(9, 9), ttlSegundos = 0, agoraMs = 1_000L)
        assertNull(cache.buscar("example.com", 1, 1, agoraMs = 1_001L))
    }

    @Test
    fun `respeita capacidade maxima removendo entrada mais antiga`() {
        val cache = CacheDns(capacidade = 2)
        cache.guardar("a.com", 1, 1, byteArrayOf(1), ttlSegundos = 60, agoraMs = 100L)
        cache.guardar("b.com", 1, 1, byteArrayOf(2), ttlSegundos = 60, agoraMs = 200L)
        cache.guardar("c.com", 1, 1, byteArrayOf(3), ttlSegundos = 60, agoraMs = 300L)

        assertNull(cache.buscar("a.com", 1, 1, agoraMs = 400L))
        assertNotNull(cache.buscar("b.com", 1, 1, agoraMs = 400L))
        assertNotNull(cache.buscar("c.com", 1, 1, agoraMs = 400L))
    }
}

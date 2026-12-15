package com.luizvieira11.brainrotblocker.sites

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class IpUdpPacoteTest {
    @Test
    fun `constantes de enderecos VPN IPv4 e IPv6 batem com o plano`() {
        assertEquals("10.111.222.1", VPN_IPV4_LOCAL)
        assertEquals("10.111.222.2", VPN_IPV4_DNS)
        assertEquals("fd00:111:222::1", VPN_IPV6_LOCAL)
        assertEquals("fd00:111:222::2", VPN_IPV6_DNS)
    }

    @Test
    fun `extrai UDP IPv4 e monta resposta com checksums validos`() {
        val payload = byteArrayOf(0x12, 0x34, 0x01, 0x00)
        val ipv4 = construirPacoteIpv4Udp(
            origem = byteArrayOf(10, 111, 222.toByte(), 1),
            destino = byteArrayOf(10, 111, 222.toByte(), 2),
            portaOrigem = 54321,
            portaDestino = 53,
            payload = payload,
        )
        val recebido = extrairPacoteUdp(ipv4)
        assertNotNull(recebido)
        assertEquals(4, recebido.versaoIp)
        assertEquals(54321, recebido.portaOrigem)
        assertEquals(53, recebido.portaDestino)
        assertContentEquals(payload, recebido.payload)

        val respostaPayload = byteArrayOf(0x12, 0x34, 0x81.toByte(), 0x80.toByte())
        val resp = montarRespostaUdp(recebido, respostaPayload)
        val respExtraido = extrairPacoteUdp(resp)
        assertNotNull(respExtraido)
        assertContentEquals(recebido.ipDestino, respExtraido.ipOrigem)
        assertContentEquals(recebido.ipOrigem, respExtraido.ipDestino)
        assertEquals(53, respExtraido.portaOrigem)
        assertEquals(54321, respExtraido.portaDestino)
        assertContentEquals(respostaPayload, respExtraido.payload)

        // Checksum IPv4 (soma de 16 bits do cabeçalho deve ser 0xFFFF)
        assertEquals(0, verificarChecksumComplementoDeUm(resp, 0, 20))
    }

    @Test
    fun `extrai UDP IPv6 e monta resposta com checksum UDP nao zero`() {
        val src = byteArrayOf(
            0xFD.toByte(), 0x00, 0x01, 0x11, 0x02, 0x22, 0, 0,
            0, 0, 0, 0, 0, 0, 0, 1,
        )
        val dst = byteArrayOf(
            0xFD.toByte(), 0x00, 0x01, 0x11, 0x02, 0x22, 0, 0,
            0, 0, 0, 0, 0, 0, 0, 2,
        )
        val payload = byteArrayOf(0xAA.toByte(), 0xBB.toByte())
        val ipv6 = ByteArray(40 + 8 + payload.size)
        ipv6[0] = 0x60 // version 6
        val udpLen = 8 + payload.size
        ipv6[4] = (udpLen ushr 8).toByte()
        ipv6[5] = udpLen.toByte()
        ipv6[6] = 17 // Next Header = UDP
        ipv6[7] = 64 // Hop limit
        src.copyInto(ipv6, 8)
        dst.copyInto(ipv6, 24)
        ipv6[40] = (12345 ushr 8).toByte()
        ipv6[41] = 12345.toByte()
        ipv6[42] = 0
        ipv6[43] = 53
        ipv6[44] = (udpLen ushr 8).toByte()
        ipv6[45] = udpLen.toByte()
        payload.copyInto(ipv6, 48)

        val recebido = extrairPacoteUdp(ipv6)
        assertNotNull(recebido)
        assertEquals(6, recebido.versaoIp)
        assertEquals(53, recebido.portaDestino)

        val resp = montarRespostaUdp(recebido, payload)
        val respExtraido = extrairPacoteUdp(resp)
        assertNotNull(respExtraido)
        assertEquals(53, respExtraido.portaOrigem)
        assertEquals(12345, respExtraido.portaDestino)
        assertContentEquals(payload, respExtraido.payload)

        // Checksum UDP nunca pode ser 0x0000 (RFC 768 / IPv6 RFC 8200)
        val udpChecksum = ((resp[46].toInt() and 0xFF) shl 8) or (resp[47].toInt() and 0xFF)
        assert(udpChecksum != 0)
    }

    @Test
    fun `ignora pacote TCP ou malformado`() {
        val tcp = ByteArray(40)
        tcp[0] = 0x45
        tcp[9] = 6 // TCP
        assertNull(extrairPacoteUdp(tcp))
        assertNull(extrairPacoteUdp(ByteArray(10)))
    }

    private fun construirPacoteIpv4Udp(
        origem: ByteArray,
        destino: ByteArray,
        portaOrigem: Int,
        portaDestino: Int,
        payload: ByteArray,
    ): ByteArray {
        val total = 20 + 8 + payload.size
        val out = ByteArray(total)
        out[0] = 0x45
        out[2] = (total ushr 8).toByte()
        out[3] = total.toByte()
        out[8] = 64
        out[9] = 17 // UDP
        origem.copyInto(out, 12)
        destino.copyInto(out, 16)
        out[20] = (portaOrigem ushr 8).toByte()
        out[21] = portaOrigem.toByte()
        out[22] = (portaDestino ushr 8).toByte()
        out[23] = portaDestino.toByte()
        val udpLen = 8 + payload.size
        out[24] = (udpLen ushr 8).toByte()
        out[25] = udpLen.toByte()
        payload.copyInto(out, 28)
        return out
    }

    private fun verificarChecksumComplementoDeUm(buf: ByteArray, inicio: Int, tamanho: Int): Int {
        var soma = 0
        var i = inicio
        while (i < inicio + tamanho) {
            val word = ((buf[i].toInt() and 0xFF) shl 8) or (buf[i + 1].toInt() and 0xFF)
            soma += word
            while (soma ushr 16 != 0) {
                soma = (soma and 0xFFFF) + (soma ushr 16)
            }
            i += 2
        }
        return soma.inv() and 0xFFFF
    }
}

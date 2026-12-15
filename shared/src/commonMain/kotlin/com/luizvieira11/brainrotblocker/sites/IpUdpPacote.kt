package com.luizvieira11.brainrotblocker.sites

const val VPN_IPV4_LOCAL = "10.111.222.1"
const val VPN_IPV4_DNS = "10.111.222.2"
const val VPN_IPV6_LOCAL = "fd00:111:222::1"
const val VPN_IPV6_DNS = "fd00:111:222::2"

private const val PROTOCOLO_UDP = 17

data class PacoteUdpRecebido(
    val versaoIp: Int,
    val ipOrigem: ByteArray,
    val ipDestino: ByteArray,
    val portaOrigem: Int,
    val portaDestino: Int,
    val payload: ByteArray,
)

fun extrairPacoteUdp(pacoteIp: ByteArray, tamanho: Int = pacoteIp.size): PacoteUdpRecebido? {
    if (tamanho < 1 || tamanho > pacoteIp.size) return null
    val versao = (pacoteIp[0].toInt() ushr 4) and 0x0F
    return when (versao) {
        4 -> extrairIpv4Udp(pacoteIp, tamanho)
        6 -> extrairIpv6Udp(pacoteIp, tamanho)
        else -> null
    }
}

fun montarRespostaUdp(recebido: PacoteUdpRecebido, payloadResposta: ByteArray): ByteArray =
    when (recebido.versaoIp) {
        4 -> montarRespostaIpv4Udp(recebido, payloadResposta)
        6 -> montarRespostaIpv6Udp(recebido, payloadResposta)
        else -> ByteArray(0)
    }

private fun extrairIpv4Udp(pacote: ByteArray, tamanho: Int): PacoteUdpRecebido? {
    if (tamanho < 28) return null
    val ihl = (pacote[0].toInt() and 0x0F) * 4
    if (ihl < 20 || tamanho < ihl + 8) return null
    if ((pacote[9].toInt() and 0xFF) != PROTOCOLO_UDP) return null

    val udpLen = u16(pacote, ihl + 4)
    if (udpLen < 8 || ihl + udpLen > tamanho) return null

    return PacoteUdpRecebido(
        versaoIp = 4,
        ipOrigem = pacote.copyOfRange(12, 16),
        ipDestino = pacote.copyOfRange(16, 20),
        portaOrigem = u16(pacote, ihl),
        portaDestino = u16(pacote, ihl + 2),
        payload = pacote.copyOfRange(ihl + 8, ihl + udpLen),
    )
}

private fun extrairIpv6Udp(pacote: ByteArray, tamanho: Int): PacoteUdpRecebido? {
    if (tamanho < 48) return null
    if ((pacote[6].toInt() and 0xFF) != PROTOCOLO_UDP) return null

    val payloadLen = u16(pacote, 4)
    if (payloadLen < 8 || 40 + payloadLen > tamanho) return null
    val udpLen = u16(pacote, 44)
    if (udpLen < 8 || udpLen > payloadLen) return null

    return PacoteUdpRecebido(
        versaoIp = 6,
        ipOrigem = pacote.copyOfRange(8, 24),
        ipDestino = pacote.copyOfRange(24, 40),
        portaOrigem = u16(pacote, 40),
        portaDestino = u16(pacote, 42),
        payload = pacote.copyOfRange(48, 40 + udpLen),
    )
}

private fun montarRespostaIpv4Udp(recebido: PacoteUdpRecebido, payloadResposta: ByteArray): ByteArray {
    val udpLen = 8 + payloadResposta.size
    val totalLen = 20 + udpLen
    val out = ByteArray(totalLen)

    out[0] = 0x45
    out[2] = (totalLen ushr 8).toByte()
    out[3] = totalLen.toByte()
    out[6] = 0x40 // Don't Fragment
    out[8] = 64 // TTL
    out[9] = PROTOCOLO_UDP.toByte()
    recebido.ipDestino.copyInto(out, 12)
    recebido.ipOrigem.copyInto(out, 16)

    val ipChecksum = checksum(somaPalavras(out, 0, 20))
    out[10] = (ipChecksum ushr 8).toByte()
    out[11] = ipChecksum.toByte()

    escreverUdp(out, offset = 20, portaOrigem = recebido.portaDestino, portaDestino = recebido.portaOrigem, payload = payloadResposta)

    var somaPseudo = somaPalavras(out, 12, 8)
    somaPseudo += PROTOCOLO_UDP
    somaPseudo += udpLen
    somaPseudo += somaPalavras(out, 20, udpLen)
    val udpChecksum = checksumUdp(somaPseudo)
    out[26] = (udpChecksum ushr 8).toByte()
    out[27] = udpChecksum.toByte()

    return out
}

private fun montarRespostaIpv6Udp(recebido: PacoteUdpRecebido, payloadResposta: ByteArray): ByteArray {
    val udpLen = 8 + payloadResposta.size
    val out = ByteArray(40 + udpLen)

    out[0] = 0x60
    out[4] = (udpLen ushr 8).toByte()
    out[5] = udpLen.toByte()
    out[6] = PROTOCOLO_UDP.toByte()
    out[7] = 64 // Hop Limit
    recebido.ipDestino.copyInto(out, 8)
    recebido.ipOrigem.copyInto(out, 24)

    escreverUdp(out, offset = 40, portaOrigem = recebido.portaDestino, portaDestino = recebido.portaOrigem, payload = payloadResposta)

    var somaPseudo = somaPalavras(out, 8, 32)
    somaPseudo += (udpLen ushr 16) and 0xFFFF
    somaPseudo += udpLen and 0xFFFF
    somaPseudo += PROTOCOLO_UDP
    somaPseudo += somaPalavras(out, 40, udpLen)
    val udpChecksum = checksumUdp(somaPseudo)
    out[46] = (udpChecksum ushr 8).toByte()
    out[47] = udpChecksum.toByte()

    return out
}

private fun escreverUdp(
    out: ByteArray,
    offset: Int,
    portaOrigem: Int,
    portaDestino: Int,
    payload: ByteArray,
) {
    val udpLen = 8 + payload.size
    out[offset] = (portaOrigem ushr 8).toByte()
    out[offset + 1] = portaOrigem.toByte()
    out[offset + 2] = (portaDestino ushr 8).toByte()
    out[offset + 3] = portaDestino.toByte()
    out[offset + 4] = (udpLen ushr 8).toByte()
    out[offset + 5] = udpLen.toByte()
    payload.copyInto(out, offset + 8)
}

private fun somaPalavras(buf: ByteArray, inicio: Int, tamanho: Int): Int {
    var soma = 0
    var i = inicio
    val fim = inicio + tamanho
    while (i + 1 < fim) {
        soma += ((buf[i].toInt() and 0xFF) shl 8) or (buf[i + 1].toInt() and 0xFF)
        i += 2
    }
    if (i < fim) {
        soma += (buf[i].toInt() and 0xFF) shl 8
    }
    return soma
}

private fun checksum(somaInicial: Int): Int {
    var soma = somaInicial
    while ((soma ushr 16) != 0) {
        soma = (soma and 0xFFFF) + (soma ushr 16)
    }
    return soma.inv() and 0xFFFF
}

private fun checksumUdp(somaInicial: Int): Int {
    val c = checksum(somaInicial)
    return if (c == 0) 0xFFFF else c
}

private fun u16(bytes: ByteArray, offset: Int): Int =
    ((bytes[offset].toInt() and 0xFF) shl 8) or (bytes[offset + 1].toInt() and 0xFF)

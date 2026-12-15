package com.luizvieira11.brainrotblocker.sites

const val RCODE_SERVFAIL = 2
const val RCODE_NXDOMAIN = 3

data class PerguntaDns(
    val nome: String,
    val tipo: Int,
    val classe: Int,
    val fimOffset: Int,
)

data class PacoteDns(
    val id: Int,
    val pergunta: PerguntaDns,
)

fun extrairPerguntaDns(bytes: ByteArray): PacoteDns? {
    if (bytes.size < 12) return null
    val qdCount = u16(bytes, 4)
    if (qdCount < 1) return null
    val (nome, fimNome) = lerNomeDns(bytes, 12) ?: return null
    if (fimNome + 4 > bytes.size) return null
    val tipo = u16(bytes, fimNome)
    val classe = u16(bytes, fimNome + 2)
    return PacoteDns(
        id = u16(bytes, 0),
        pergunta = PerguntaDns(nome = nome, tipo = tipo, classe = classe, fimOffset = fimNome + 4),
    )
}

fun ajustarIdDns(bytes: ByteArray, novoId: Int): ByteArray {
    if (bytes.size < 2) return bytes
    val copia = bytes.copyOf()
    copia[0] = (novoId ushr 8).toByte()
    copia[1] = novoId.toByte()
    return copia
}

fun montarRespostaErroDns(consulta: ByteArray, rcode: Int): ByteArray {
    if (consulta.size < 12) return ByteArray(0)
    val pergunta = extrairPerguntaDns(consulta)?.pergunta
    val tamanho = pergunta?.fimOffset ?: 12
    val out = ByteArray(tamanho)
    out[0] = consulta[0]
    out[1] = consulta[1]
    val rd = consulta[2].toInt() and 0x01
    out[2] = (0x80 or rd).toByte() // QR=1, Opcode=0, AA=0, TC=0, RD
    out[3] = (0x80 or (rcode and 0x0F)).toByte() // RA=1, Z=0, RCODE
    if (pergunta != null) {
        out[4] = 0
        out[5] = 1 // QDCOUNT = 1
        consulta.copyInto(out, destinationOffset = 12, startIndex = 12, endIndex = pergunta.fimOffset)
    }
    return out
}

fun extrairMenorTtlSegundos(resposta: ByteArray): Int {
    if (resposta.size < 12) return 0
    val qdCount = u16(resposta, 4)
    val anCount = u16(resposta, 6)
    if (anCount == 0) return 0

    var pos = 12
    repeat(qdCount) {
        val (_, fimNome) = lerNomeDns(resposta, pos) ?: return 0
        if (fimNome + 4 > resposta.size) return 0
        pos = fimNome + 4
    }

    var menorTtl = Int.MAX_VALUE
    repeat(anCount) {
        val (_, fimNome) = lerNomeDns(resposta, pos) ?: return 0
        if (fimNome + 10 > resposta.size) return 0
        val ttl = u32(resposta, fimNome + 4).coerceAtLeast(0)
        val rdLength = u16(resposta, fimNome + 8)
        val prox = fimNome + 10 + rdLength
        if (prox > resposta.size) return 0
        if (ttl < menorTtl) menorTtl = ttl
        pos = prox
    }
    return if (menorTtl == Int.MAX_VALUE) 0 else menorTtl
}

private fun lerNomeDns(bytes: ByteArray, inicio: Int): Pair<String, Int>? {
    if (inicio < 0 || inicio >= bytes.size) return null
    val rotulos = mutableListOf<String>()
    val visitados = mutableSetOf<Int>()
    var pos = inicio
    var fimOffset = -1
    var saltos = 0

    while (true) {
        if (pos >= bytes.size) return null
        val len = bytes[pos].toInt() and 0xFF
        if (len == 0) {
            if (fimOffset < 0) fimOffset = pos + 1
            break
        }
        if ((len and 0xC0) == 0xC0) {
            if (pos + 1 >= bytes.size) return null
            val ptr = ((len and 0x3F) shl 8) or (bytes[pos + 1].toInt() and 0xFF)
            if (ptr >= bytes.size || !visitados.add(ptr) || ++saltos > 16) return null
            if (fimOffset < 0) fimOffset = pos + 2
            pos = ptr
        } else if ((len and 0xC0) == 0) {
            val prox = pos + 1 + len
            if (prox > bytes.size) return null
            rotulos.add(bytes.decodeToString(pos + 1, prox))
            pos = prox
        } else {
            return null
        }
    }

    return rotulos.joinToString(".") to fimOffset
}

private fun u16(bytes: ByteArray, offset: Int): Int =
    ((bytes[offset].toInt() and 0xFF) shl 8) or (bytes[offset + 1].toInt() and 0xFF)

private fun u32(bytes: ByteArray, offset: Int): Int =
    ((bytes[offset].toInt() and 0xFF) shl 24) or
        ((bytes[offset + 1].toInt() and 0xFF) shl 16) or
        ((bytes[offset + 2].toInt() and 0xFF) shl 8) or
        (bytes[offset + 3].toInt() and 0xFF)

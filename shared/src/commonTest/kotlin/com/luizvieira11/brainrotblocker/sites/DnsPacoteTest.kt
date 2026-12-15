package com.luizvieira11.brainrotblocker.sites

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DnsPacoteTest {
    @Test
    fun `extrai pergunta de consulta DNS padrao`() {
        val consulta = construirConsultaDns(id = 0x1234, dominio = "www.example.com", tipo = 1, classe = 1)
        val pacote = extrairPerguntaDns(consulta)
        assertNotNull(pacote)
        assertEquals(0x1234, pacote.id)
        assertEquals("www.example.com", pacote.pergunta.nome)
        assertEquals(1, pacote.pergunta.tipo)
        assertEquals(1, pacote.pergunta.classe)
    }

    @Test
    fun `protege contra loop de ponteiro RFC 1035`() {
        // Header 12 bytes, QDCOUNT=1, QNAME no offset 12 aponta para offset 12 (loop)
        val malformado = ByteArray(18)
        malformado[0] = 0x01
        malformado[1] = 0x02
        malformado[5] = 0x01 // QDCOUNT = 1
        malformado[12] = 0xC0.toByte()
        malformado[13] = 12.toByte()
        malformado[14] = 0x00
        malformado[15] = 0x01
        malformado[16] = 0x00
        malformado[17] = 0x01

        assertNull(extrairPerguntaDns(malformado))
    }

    @Test
    fun `monta resposta NXDOMAIN e SERVFAIL preservando id e pergunta`() {
        val consulta = construirConsultaDns(id = 0xABCD, dominio = "sub.example.com", tipo = 28, classe = 1)
        val nx = montarRespostaErroDns(consulta, RCODE_NXDOMAIN)
        assertEquals(0xAB, nx[0].toInt() and 0xFF)
        assertEquals(0xCD, nx[1].toInt() and 0xFF)
        assertTrue((nx[2].toInt() and 0x80) != 0) // QR = 1
        assertEquals(3, nx[3].toInt() and 0x0F) // RCODE = 3 (NXDOMAIN)
        assertEquals(1, ((nx[4].toInt() and 0xFF) shl 8) or (nx[5].toInt() and 0xFF)) // QDCOUNT = 1
        assertEquals(0, ((nx[6].toInt() and 0xFF) shl 8) or (nx[7].toInt() and 0xFF)) // ANCOUNT = 0

        val sf = montarRespostaErroDns(consulta, RCODE_SERVFAIL)
        assertEquals(2, sf[3].toInt() and 0x0F) // RCODE = 2 (SERVFAIL)
    }

    @Test
    fun `montarRespostaErroDns retorna vazio quando consulta tem menos de 12 bytes`() {
        assertTrue(montarRespostaErroDns(ByteArray(5), RCODE_SERVFAIL).isEmpty())
    }

    @Test
    fun `extrai menor TTL da secao de respostas com ponteiro comprimido`() {
        val resposta = construirRespostaDns(
            id = 0x0001,
            dominio = "example.com",
            ttls = listOf(300, 45, 120),
        )
        assertEquals(45, extrairMenorTtlSegundos(resposta))
    }

    companion object {
        fun construirConsultaDns(id: Int, dominio: String, tipo: Int = 1, classe: Int = 1): ByteArray {
            val qname = codificarNomeDns(dominio)
            val out = ByteArray(12 + qname.size + 4)
            out[0] = (id ushr 8).toByte()
            out[1] = id.toByte()
            out[2] = 0x01 // RD = 1
            out[5] = 0x01 // QDCOUNT = 1
            qname.copyInto(out, 12)
            val off = 12 + qname.size
            out[off] = (tipo ushr 8).toByte()
            out[off + 1] = tipo.toByte()
            out[off + 2] = (classe ushr 8).toByte()
            out[off + 3] = classe.toByte()
            return out
        }

        fun construirRespostaDns(id: Int, dominio: String, ttls: List<Int>): ByteArray {
            val qname = codificarNomeDns(dominio)
            val headerAndQ = ByteArray(12 + qname.size + 4)
            headerAndQ[0] = (id ushr 8).toByte()
            headerAndQ[1] = id.toByte()
            headerAndQ[2] = 0x81.toByte() // QR=1, RD=1
            headerAndQ[3] = 0x80.toByte() // RA=1
            headerAndQ[5] = 0x01 // QDCOUNT = 1
            headerAndQ[6] = (ttls.size ushr 8).toByte()
            headerAndQ[7] = ttls.size.toByte() // ANCOUNT
            qname.copyInto(headerAndQ, 12)
            val qEnd = 12 + qname.size
            headerAndQ[qEnd + 1] = 0x01 // QTYPE A
            headerAndQ[qEnd + 3] = 0x01 // QCLASS IN

            val rrSize = 16 // 2 (ptr) + 2 (type) + 2 (class) + 4 (ttl) + 2 (rdlength) + 4 (ipv4)
            val out = ByteArray(headerAndQ.size + ttls.size * rrSize)
            headerAndQ.copyInto(out)
            var pos = headerAndQ.size
            for (ttl in ttls) {
                out[pos] = 0xC0.toByte()
                out[pos + 1] = 12.toByte() // pointer to offset 12
                out[pos + 3] = 0x01 // TYPE A
                out[pos + 5] = 0x01 // CLASS IN
                out[pos + 6] = (ttl ushr 24).toByte()
                out[pos + 7] = (ttl ushr 16).toByte()
                out[pos + 8] = (ttl ushr 8).toByte()
                out[pos + 9] = ttl.toByte()
                out[pos + 11] = 0x04 // RDLENGTH = 4
                out[pos + 12] = 93.toByte()
                out[pos + 13] = 184.toByte()
                out[pos + 14] = 216.toByte()
                out[pos + 15] = 34.toByte()
                pos += rrSize
            }
            return out
        }

        private fun codificarNomeDns(dominio: String): ByteArray {
            val rotulos = dominio.split('.')
            val bytes = mutableListOf<Byte>()
            for (r in rotulos) {
                val b = r.encodeToByteArray()
                bytes.add(b.size.toByte())
                b.forEach { bytes.add(it) }
            }
            bytes.add(0)
            return bytes.toByteArray()
        }
    }
}

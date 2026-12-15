package com.luizvieira11.brainrotblocker

import com.luizvieira11.brainrotblocker.sites.Provedor
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.net.Socket
import java.net.SocketAddress
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong
import kotlin.concurrent.thread
import javax.net.ssl.HandshakeCompletedListener
import javax.net.ssl.SNIHostName
import javax.net.ssl.SSLParameters
import javax.net.ssl.SSLSession
import javax.net.ssl.SSLSocket
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ClienteDoTTest {
    private open class RawSocketFalso : Socket() {
        var conectado = false
        var fechado = false
        val ordem = mutableListOf<String>()
        var erroAoConectar: IOException? = null

        override fun connect(endpoint: SocketAddress?, timeout: Int) {
            ordem.add("connect")
            erroAoConectar?.let { throw it }
            conectado = true
        }

        override fun close() {
            fechado = true
        }

        override fun isClosed() = fechado
    }

    private open class SslSocketFalso(
        private val raw: RawSocketFalso,
        private val respostaBytes: ByteArray,
        private val erroAoEscrever: IOException? = null,
        private val erroHandshake: IOException? = null,
    ) : SSLSocket() {
        var params = SSLParameters()
        var timeoutDefinido = 0
        var handshakeFeito = false
        var fechado = false
        val saida = ByteArrayOutputStream()
        private val entrada = ByteArrayInputStream(respostaBytes)

        override fun setSSLParameters(params: SSLParameters) {
            this.params = params
        }

        override fun getSSLParameters(): SSLParameters = params

        override fun setSoTimeout(timeout: Int) {
            timeoutDefinido = timeout
        }

        override fun startHandshake() {
            raw.ordem.add("handshake")
            erroHandshake?.let { throw it }
            handshakeFeito = true
        }

        override fun getOutputStream(): OutputStream = object : OutputStream() {
            override fun write(b: Int) {
                erroAoEscrever?.let { throw it }
                saida.write(b)
            }

            override fun write(b: ByteArray, off: Int, len: Int) {
                erroAoEscrever?.let { throw it }
                saida.write(b, off, len)
            }
        }

        override fun getInputStream(): InputStream = entrada
        override fun isClosed() = fechado || raw.isClosed
        override fun isConnected() = raw.conectado && !isClosed
        override fun close() {
            fechado = true
            raw.close()
        }

        override fun getSupportedCipherSuites() = emptyArray<String>()
        override fun getEnabledCipherSuites() = emptyArray<String>()
        override fun setEnabledCipherSuites(suites: Array<out String>?) = Unit
        override fun getSupportedProtocols() = emptyArray<String>()
        override fun getEnabledProtocols() = emptyArray<String>()
        override fun setEnabledProtocols(protocols: Array<out String>?) = Unit
        override fun getSession(): SSLSession? = null
        override fun addHandshakeCompletedListener(listener: HandshakeCompletedListener?) = Unit
        override fun removeHandshakeCompletedListener(listener: HandshakeCompletedListener?) = Unit
        override fun setUseClientMode(mode: Boolean) = Unit
        override fun getUseClientMode() = true
        override fun setNeedClientAuth(need: Boolean) = Unit
        override fun getNeedClientAuth() = false
        override fun setWantClientAuth(want: Boolean) = Unit
        override fun getWantClientAuth() = false
        override fun setEnableSessionCreation(flag: Boolean) = Unit
        override fun getEnableSessionCreation() = true
    }

    private fun frame(payload: ByteArray): ByteArray =
        byteArrayOf((payload.size ushr 8).toByte(), payload.size.toByte()) + payload

    @Test
    fun `protege socket antes de conectar usa framing big-endian e configura HTTPS e SNI`() {
        val raw = RawSocketFalso()
        val respEsperada = byteArrayOf(0x12, 0x34, 0x81.toByte(), 0x80.toByte())
        lateinit var sslUsado: SslSocketFalso
        val eventos = mutableListOf<String>()

        val cliente = ClienteDoT(
            provedor = { Provedor("p", "dns.example.com", listOf("1.1.1.3")) },
            protegerSocket = { sock ->
                eventos.add("protect")
                (sock as RawSocketFalso).ordem.add("protect")
                true
            },
            fabricaRaw = { raw },
            fabricaSsl = { r, _, _, _ ->
                SslSocketFalso(r as RawSocketFalso, frame(respEsperada)).also { sslUsado = it }
            },
            agoraMs = { 1_000L },
        )

        val consulta = byteArrayOf(0x12, 0x34, 0x01, 0x00)
        val resposta = cliente.consultar(consulta)

        assertArrayEquals(respEsperada, resposta)
        assertEquals(listOf("protect", "connect", "handshake"), raw.ordem)
        assertArrayEquals(frame(consulta), sslUsado.saida.toByteArray())
        assertEquals("HTTPS", sslUsado.params.endpointIdentificationAlgorithm)
        assertEquals(listOf(SNIHostName("dns.example.com")), sslUsado.params.serverNames)
        assertTrue(sslUsado.timeoutDefinido in 1..3_000)
    }

    @Test
    fun `falha de protect nao conecta e retorna null`() {
        val raw = RawSocketFalso()
        val cliente = ClienteDoT(
            provedor = { Provedor("p", "dns.example.com", listOf("1.1.1.3")) },
            protegerSocket = { false },
            fabricaRaw = { raw },
            agoraMs = { 1_000L },
        )
        assertNull(cliente.consultar(byteArrayOf(1, 2, 3)))
        assertFalse(raw.conectado)
        assertEquals(emptyList<String>(), raw.ordem)
    }

    @Test
    fun `erro TLS no primeiro IP tenta secundario e se ambos falharem retorna null sem UDP`() {
        val raws = mutableListOf<RawSocketFalso>()
        val cliente = ClienteDoT(
            provedor = { Provedor("p", "dns.example.com", listOf("1.1.1.3", "1.0.0.3")) },
            protegerSocket = { true },
            fabricaRaw = { RawSocketFalso().also { raws.add(it) } },
            fabricaSsl = { r, _, _, _ ->
                SslSocketFalso(r as RawSocketFalso, ByteArray(0), erroHandshake = IOException("TLS fail"))
            },
            agoraMs = { 1_000L },
        )

        assertNull(cliente.consultar(byteArrayOf(1, 2, 3)))
        assertEquals(2, raws.size)
        assertTrue(raws.all { it.fechado })
    }

    @Test
    fun `reutiliza conexao TLS aberta e faz 1 retry se socket fechar`() {
        val raws = mutableListOf<RawSocketFalso>()
        val resp1 = byteArrayOf(0x01, 0x02)
        val resp2 = byteArrayOf(0x03, 0x04)
        val resp3 = byteArrayOf(0x05, 0x06)
        var chamadasSsl = 0

        val cliente = ClienteDoT(
            provedor = { Provedor("p", "dns.example.com", listOf("1.1.1.3")) },
            protegerSocket = { true },
            fabricaRaw = { RawSocketFalso().also { raws.add(it) } },
            fabricaSsl = { r, _, _, _ ->
                chamadasSsl++
                if (chamadasSsl == 1) {
                    // Primeira conexão responde 1 e 2, depois EOF/erro na 3ª
                    SslSocketFalso(r as RawSocketFalso, frame(resp1) + frame(resp2))
                } else {
                    SslSocketFalso(r as RawSocketFalso, frame(resp3))
                }
            },
            agoraMs = { 1_000L },
        )

        assertArrayEquals(resp1, cliente.consultar(byteArrayOf(1)))
        assertArrayEquals(resp2, cliente.consultar(byteArrayOf(2)))
        assertEquals(1, chamadasSsl) // Reutilizou!

        // Na 3ª chamada, o stream da 1ª conexão acabou (EOF -> IOException), deve fazer 1 retry
        assertArrayEquals(resp3, cliente.consultar(byteArrayOf(3)))
        assertEquals(2, chamadasSsl)
    }

    @Test
    fun `fechar nao bloqueia enquanto consultar esta travado em IO e desbloqueia worker`() {
        val noRead = CountDownLatch(1)
        val workerTerminou = CountDownLatch(1)
        val raw = RawSocketFalso()
        lateinit var sslBloqueado: SslSocketFalso
        val erroLeitura = CountDownLatch(1)

        val cliente = ClienteDoT(
            provedor = { Provedor("p", "dns.example.com", listOf("1.1.1.3")) },
            protegerSocket = { true },
            fabricaRaw = { raw },
            fabricaSsl = { r, _, _, _ ->
                object : SslSocketFalso(r as RawSocketFalso, ByteArray(0)) {
                    override fun getInputStream(): InputStream = object : InputStream() {
                        override fun read(): Int {
                            noRead.countDown()
                            erroLeitura.await(3, TimeUnit.SECONDS)
                            throw IOException("socket fechado")
                        }
                    }

                    override fun close() {
                        super.close()
                        erroLeitura.countDown()
                    }
                }.also { sslBloqueado = it }
            },
            agoraMs = { 1_000L },
        )

        var resposta: ByteArray? = byteArrayOf(1)
        thread {
            resposta = cliente.consultar(byteArrayOf(1, 2))
            workerTerminou.countDown()
        }

        assertTrue(noRead.await(2, TimeUnit.SECONDS))
        val inicio = System.nanoTime()
        cliente.fechar()
        val duracaoMs = (System.nanoTime() - inicio) / 1_000_000
        assertTrue("fechar() demorou ${duracaoMs}ms", duracaoMs < 200)
        assertTrue(workerTerminou.await(2, TimeUnit.SECONDS))
        assertTrue(sslBloqueado.isClosed)
        assertNull(resposta)
    }

    @Test
    fun `teto estrito de 3s desconta tempo de connect no timeout do SSL e aborta se esgotado`() {
        val relogio = AtomicLong(1_000L)
        lateinit var sslUsado: SslSocketFalso
        val respEsperada = byteArrayOf(0x01, 0x02)

        val rawLento = object : RawSocketFalso() {
            override fun connect(endpoint: SocketAddress?, timeout: Int) {
                super.connect(endpoint, timeout)
                relogio.addAndGet(2_000L)
            }
        }
        val cliente1 = ClienteDoT(
            provedor = { Provedor("p", "dns.example.com", listOf("1.1.1.3")) },
            protegerSocket = { true },
            fabricaRaw = { rawLento },
            fabricaSsl = { r, _, _, _ ->
                SslSocketFalso(r as RawSocketFalso, frame(respEsperada)).also { sslUsado = it }
            },
            agoraMs = { relogio.get() },
        )
        assertArrayEquals(respEsperada, cliente1.consultar(byteArrayOf(1)))
        assertEquals(1_000, sslUsado.timeoutDefinido)

        relogio.set(1_000L)
        val rawEsgotado = object : RawSocketFalso() {
            override fun connect(endpoint: SocketAddress?, timeout: Int) {
                super.connect(endpoint, timeout)
                relogio.addAndGet(3_000L)
            }
        }
        var sslChamado = false
        val cliente2 = ClienteDoT(
            provedor = { Provedor("p", "dns.example.com", listOf("1.1.1.3")) },
            protegerSocket = { true },
            fabricaRaw = { rawEsgotado },
            fabricaSsl = { r, _, _, _ ->
                sslChamado = true
                SslSocketFalso(r as RawSocketFalso, frame(respEsperada))
            },
            agoraMs = { relogio.get() },
        )
        assertNull(cliente2.consultar(byteArrayOf(1)))
        assertFalse(sslChamado)
    }

    @Test
    fun `RN-55 fabrica padrao vincula socket com FD antes de protegerSocket e fecha sem conectar`() {
        var capturado: Socket? = null
        var estavaVinculado = false
        var portaLocal = -1
        val cliente = ClienteDoT(
            provedor = { Provedor("p", "dns.example.com", listOf("1.1.1.3")) },
            protegerSocket = { sock ->
                capturado = sock
                estavaVinculado = sock.isBound
                portaLocal = sock.localPort
                false
            },
            agoraMs = { 1_000L },
        )

        assertNull(cliente.consultar(byteArrayOf(1, 2, 3)))
        assertTrue(estavaVinculado)
        assertTrue(portaLocal > 0)
        assertTrue(capturado?.isClosed == true)
    }

    @Test
    fun `RN-55 excecao na fabricaRaw e capturada e retorna null`() {
        val cliente = ClienteDoT(
            provedor = { Provedor("p", "dns.example.com", listOf("1.1.1.3")) },
            protegerSocket = { true },
            fabricaRaw = { throw IOException("bind falhou") },
            agoraMs = { 1_000L },
        )

        assertNull(cliente.consultar(byteArrayOf(1, 2, 3)))
    }

    @Test
    fun `RN-55 fechar executa close do SSLSocket fora da thread chamadora`() {
        val fechou = CountDownLatch(1)
        var threadDoClose: Thread? = null
        lateinit var sslUsado: SslSocketFalso
        val resp = byteArrayOf(0x01, 0x02)

        val cliente = ClienteDoT(
            provedor = { Provedor("p", "dns.example.com", listOf("1.1.1.3")) },
            protegerSocket = { true },
            fabricaRaw = { RawSocketFalso() },
            fabricaSsl = { r, _, _, _ ->
                object : SslSocketFalso(r as RawSocketFalso, frame(resp)) {
                    override fun close() {
                        threadDoClose = Thread.currentThread()
                        super.close()
                        fechou.countDown()
                    }
                }.also { sslUsado = it }
            },
            agoraMs = { 1_000L },
        )

        assertArrayEquals(resp, cliente.consultar(byteArrayOf(1, 2)))
        cliente.fechar()
        assertTrue(fechou.await(2, TimeUnit.SECONDS))
        assertNotEquals(Thread.currentThread(), threadDoClose)
        assertTrue(sslUsado.isClosed)
    }
}

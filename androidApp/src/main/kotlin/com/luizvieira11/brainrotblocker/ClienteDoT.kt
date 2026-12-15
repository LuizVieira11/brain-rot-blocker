package com.luizvieira11.brainrotblocker

import android.os.SystemClock
import com.luizvieira11.brainrotblocker.sites.EncaminhadorDoT
import com.luizvieira11.brainrotblocker.sites.Provedor
import java.io.DataInputStream
import java.io.EOFException
import java.io.IOException
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.util.concurrent.atomic.AtomicLong
import javax.net.ssl.SNIHostName
import javax.net.ssl.SSLSocket
import javax.net.ssl.SSLSocketFactory

internal class ClienteDoT(
    private val provedor: () -> Provedor,
    private val protegerSocket: (Socket) -> Boolean,
    private val fabricaRaw: () -> Socket = { Socket().apply { bind(null) } },
    private val fabricaSsl: (Socket, String, Int, Boolean) -> SSLSocket = { raw, host, porta, autoClose ->
        (SSLSocketFactory.getDefault() as SSLSocketFactory).createSocket(raw, host, porta, autoClose) as SSLSocket
    },
    private val timeoutMs: Int = 3_000,
    private val agoraMs: () -> Long = { SystemClock.elapsedRealtime() },
    private val executarFechamento: (Runnable) -> Unit = { tarefa ->
        Thread(tarefa, "DoTClose").apply { isDaemon = true }.start()
    },
) : EncaminhadorDoT {

    private val lock = Any()
    private val geracao = AtomicLong(0)

    @Volatile
    private var socketAtual: SSLSocket? = null

    @Volatile
    private var socketAtivo: Socket? = null

    private var provedorAtualId: String? = null

    override fun consultar(consultaDns: ByteArray): ByteArray? = synchronized(lock) {
        val g = geracao.get()
        val destino = provedor()
        if (provedorAtualId != destino.id) {
            fecharAtual()
            provedorAtualId = destino.id
        }

        val prazoFinal = agoraMs() + timeoutMs
        val existente = socketAtual
        if (existente != null && !existente.isClosed && existente.isConnected) {
            val restante = (prazoFinal - agoraMs()).toInt()
            if (restante > 0) {
                try {
                    existente.soTimeout = restante
                    socketAtivo = existente
                    val resp = trocarMensagens(existente, consultaDns)
                    if (geracao.get() != g) {
                        fecharAtual()
                        return@synchronized null
                    }
                    return@synchronized resp
                } catch (_: IOException) {
                    fecharAtual()
                } finally {
                    socketAtivo = null
                }
            } else {
                fecharAtual()
            }
        }

        for (ip in destino.ips) {
            if (geracao.get() != g) return@synchronized null
            val restante = (prazoFinal - agoraMs()).toInt()
            if (restante <= 0) break
            val ssl = conectar(ip, destino.hostname, prazoFinal, g) ?: continue
            val restanteIo = (prazoFinal - agoraMs()).toInt()
            if (restanteIo <= 0 || geracao.get() != g) {
                fecharSilencioso(ssl)
                return@synchronized null
            }
            try {
                ssl.soTimeout = restanteIo
                socketAtual = ssl
                socketAtivo = ssl
                val resp = trocarMensagens(ssl, consultaDns)
                if (geracao.get() != g) {
                    fecharAtual()
                    return@synchronized null
                }
                return@synchronized resp
            } catch (_: IOException) {
                fecharAtual()
            } finally {
                socketAtivo = null
            }
        }
        null
    }

    /** Não bloqueia esperando I/O em curso nem envia TLS close_notify na main thread. */
    fun fechar() {
        geracao.incrementAndGet()
        val atual = socketAtual
        socketAtual = null
        val ativo = socketAtivo
        socketAtivo = null
        if (atual == null && ativo == null) return
        executarFechamento {
            fecharSilencioso(atual)
            if (ativo !== atual) fecharSilencioso(ativo)
        }
    }

    private fun conectar(ip: String, hostname: String, prazoFinal: Long, g: Long): SSLSocket? {
        var raw: Socket? = null
        return try {
            raw = fabricaRaw()
            socketAtivo = raw
            if (geracao.get() != g || !protegerSocket(raw)) {
                fecharSilencioso(raw)
                return null
            }
            val restanteConnect = (prazoFinal - agoraMs()).toInt()
            if (restanteConnect <= 0 || geracao.get() != g) {
                fecharSilencioso(raw)
                return null
            }
            val endereco = InetSocketAddress(InetAddress.getByName(ip), PORTA_DOT)
            raw.connect(endereco, restanteConnect)

            val restanteSsl = (prazoFinal - agoraMs()).toInt()
            if (restanteSsl <= 0 || geracao.get() != g) {
                fecharSilencioso(raw)
                return null
            }
            val ssl = fabricaSsl(raw, hostname, PORTA_DOT, true)
            socketAtivo = ssl
            ssl.soTimeout = restanteSsl
            ssl.sslParameters = ssl.sslParameters.apply {
                endpointIdentificationAlgorithm = "HTTPS"
                serverNames = listOf(SNIHostName(hostname))
            }
            ssl.startHandshake()
            if (geracao.get() != g) {
                fecharSilencioso(ssl)
                return null
            }
            ssl
        } catch (_: Exception) {
            fecharSilencioso(raw)
            null
        } finally {
            if (raw != null && socketAtivo === raw) socketAtivo = null
        }
    }

    private fun trocarMensagens(ssl: SSLSocket, consultaDns: ByteArray): ByteArray {
        val out = ssl.getOutputStream()
        val len = consultaDns.size
        val quadro = ByteArray(2 + len)
        quadro[0] = (len ushr 8).toByte()
        quadro[1] = len.toByte()
        consultaDns.copyInto(quadro, 2)
        out.write(quadro)
        out.flush()

        val input = DataInputStream(ssl.getInputStream())
        val b0 = input.read()
        val b1 = input.read()
        if (b0 < 0 || b1 < 0) throw EOFException("Conexao DoT encerrada")
        val respLen = (b0 shl 8) or b1
        if (respLen <= 0 || respLen > 65_535) throw IOException("Tamanho DNS invalido: $respLen")
        val resposta = ByteArray(respLen)
        input.readFully(resposta)
        return resposta
    }

    private fun fecharAtual() {
        val atual = socketAtual
        socketAtual = null
        fecharSilencioso(atual)
    }

    private fun fecharSilencioso(socket: Socket?) {
        try {
            socket?.close()
        } catch (_: IOException) {
        }
    }

    private companion object {
        const val PORTA_DOT = 853
    }
}

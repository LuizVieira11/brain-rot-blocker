package com.luizvieira11.brainrotblocker.sites

import java.util.concurrent.CountDownLatch
import java.util.concurrent.atomic.AtomicReference
import kotlin.concurrent.thread
import kotlin.test.Test
import kotlin.test.assertNull

class CacheDnsConcorrenciaTest {
    @Test
    fun `RN-55 acesso concorrente a CacheDns nao falha nem corrompe estado`() {
        val cache = CacheDns(capacidade = 16)
        val threads = 8
        val inicio = CountDownLatch(1)
        val fim = CountDownLatch(threads)
        val erro = AtomicReference<Throwable?>(null)

        repeat(threads) { id ->
            thread {
                try {
                    inicio.await()
                    val resposta = byteArrayOf(id.toByte(), 2, 3, 4)
                    for (i in 0 until 5_000) {
                        val nome = "host-${i % 32}.example.com"
                        val agora = i.toLong() * 10L
                        when (i % 5) {
                            0 -> cache.limpar()
                            1, 2 -> cache.guardar(nome, 1, 1, resposta, ttlSegundos = 60, agoraMs = agora)
                            else -> cache.buscar(nome, 1, 1, agoraMs = agora)
                        }
                    }
                } catch (t: Throwable) {
                    erro.compareAndSet(null, t)
                } finally {
                    fim.countDown()
                }
            }
        }

        inicio.countDown()
        fim.await()
        assertNull(erro.get(), "Erro em acesso concorrente: ${erro.get()}")
    }
}

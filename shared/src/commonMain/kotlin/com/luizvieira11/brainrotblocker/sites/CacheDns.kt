package com.luizvieira11.brainrotblocker.sites

class CacheDns(private val capacidade: Int = 512) {
    private data class Entrada(val resposta: ByteArray, val expiraEmMs: Long)

    private val lock = Any()
    private val entradas = LinkedHashMap<String, Entrada>()

    fun buscar(nome: String, tipo: Int, classe: Int, agoraMs: Long): ByteArray? = sincronizado(lock) {
        val k = chave(nome, tipo, classe)
        val entrada = entradas[k] ?: return@sincronizado null
        if (agoraMs >= entrada.expiraEmMs) {
            entradas.remove(k)
            return@sincronizado null
        }
        entrada.resposta.copyOf()
    }

    fun guardar(
        nome: String,
        tipo: Int,
        classe: Int,
        resposta: ByteArray,
        ttlSegundos: Int,
        agoraMs: Long,
    ) {
        if (ttlSegundos <= 0 || capacidade <= 0) return
        sincronizado(lock) {
            val k = chave(nome, tipo, classe)
            if (!entradas.containsKey(k) && entradas.size >= capacidade) {
                val maisAntiga = entradas.keys.firstOrNull()
                if (maisAntiga != null) entradas.remove(maisAntiga)
            }
            entradas[k] = Entrada(
                resposta = resposta.copyOf(),
                expiraEmMs = agoraMs + ttlSegundos * 1_000L,
            )
        }
    }

    fun limpar() = sincronizado(lock) {
        entradas.clear()
    }

    private fun chave(nome: String, tipo: Int, classe: Int): String =
        "${normalizarDominio(nome)}:$tipo:$classe"
}

package com.luizvieira11.brainrotblocker.sites

fun interface EncaminhadorDoT {
    fun consultar(consultaDns: ByteArray): ByteArray?
}

class ResolvedorDns(
    private val cache: CacheDns = CacheDns(),
    private val agoraMs: () -> Long,
) {
    fun resolver(
        consultaDns: ByteArray,
        listaPessoal: List<String>,
        upstream: EncaminhadorDoT,
    ): ByteArray {
        val pacote = extrairPerguntaDns(consultaDns)
            ?: return montarRespostaErroDns(consultaDns, RCODE_SERVFAIL)

        val pergunta = pacote.pergunta
        if (estaNaListaPessoal(pergunta.nome, listaPessoal)) {
            return montarRespostaErroDns(consultaDns, RCODE_NXDOMAIN)
        }

        val agora = agoraMs()
        val emCache = cache.buscar(pergunta.nome, pergunta.tipo, pergunta.classe, agora)
        if (emCache != null) {
            return ajustarIdDns(emCache, pacote.id)
        }

        val resposta = upstream.consultar(consultaDns)
            ?: return montarRespostaErroDns(consultaDns, RCODE_SERVFAIL)

        val ttl = extrairMenorTtlSegundos(resposta)
        if (ttl > 0) {
            cache.guardar(pergunta.nome, pergunta.tipo, pergunta.classe, resposta, ttl, agora)
        }
        return ajustarIdDns(resposta, pacote.id)
    }
}

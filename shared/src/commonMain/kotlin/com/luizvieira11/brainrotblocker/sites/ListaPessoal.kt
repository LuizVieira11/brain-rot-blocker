package com.luizvieira11.brainrotblocker.sites

/** Normaliza entrada de domínio: remove esquema, caminho, porta, espaços, caixa e ponto final. */
fun normalizarDominio(entrada: String): String {
    var s = entrada.trim().lowercase()
    val idxEsquema = s.indexOf("://")
    if (idxEsquema >= 0) {
        s = s.substring(idxEsquema + 3)
    }
    val idxBarra = s.indexOfAny(charArrayOf('/', '?', '#'))
    if (idxBarra >= 0) {
        s = s.substring(0, idxBarra)
    }
    val idxPorta = s.lastIndexOf(':')
    if (idxPorta >= 0 && !s.contains(']')) {
        s = s.substring(0, idxPorta)
    }
    return s.trim('.')
}

/** Valida hostname DNS (sem esquema/caminho, >= 2 rótulos, TLD não puramente numérico). */
fun dominioValido(dominio: String): Boolean {
    if (dominio.isEmpty() || dominio.length > 253) return false
    val rotulos = dominio.split('.')
    if (rotulos.size < 2) return false
    for (rotulo in rotulos) {
        if (rotulo.isEmpty() || rotulo.length > 63) return false
        if (rotulo.first() == '-' || rotulo.last() == '-') return false
        if (!rotulo.all { it in 'a'..'z' || it in '0'..'9' || it == '-' }) return false
    }
    val tld = rotulos.last()
    if (tld.all { it in '0'..'9' }) return false
    return true
}

/** RN-55: casa domínio exato ou subdomínio (ex.: sub.example.com casa example.com; notexample.com não). */
fun estaNaListaPessoal(dominio: String, lista: List<String>): Boolean {
    if (lista.isEmpty()) return false
    val normalizado = normalizarDominio(dominio)
    if (normalizado.isEmpty()) return false
    return lista.any { item ->
        val alvo = normalizarDominio(item)
        alvo.isNotEmpty() && (normalizado == alvo || normalizado.endsWith(".$alvo"))
    }
}

fun listaPessoalDeTexto(texto: String): List<String> =
    texto.split(",", "\n", ";")
        .map(::normalizarDominio)
        .filter(::dominioValido)
        .distinct()

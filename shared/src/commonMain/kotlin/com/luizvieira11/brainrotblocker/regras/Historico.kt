package com.luizvieira11.brainrotblocker.regras

enum class TipoEvento {
    ACESSIBILIDADE_DESLIGADA, ACESSIBILIDADE_RELIGADA, ADMIN_DESATIVADO, AJUSTE_HORA, DESBLOQUEIO_QUEBRADA,
    ESQUECI_INICIADA, DNS_DESLIGADO, VPN_DERRUBADA, NAVEGADORES_BLOQUEADOS,
}

data class Evento(val tipo: TipoEvento, val quandoEpochMs: Long)

const val MAXIMO_EVENTOS = 100

/** RN-46: o mais antigo sai. "Desligada" não repete antes de "religada", que só vem depois de uma "desligada". */
fun registrar(lista: List<Evento>, evento: Evento): List<Evento> {
    val desligada = lista.lastOrNull {
        it.tipo == TipoEvento.ACESSIBILIDADE_DESLIGADA || it.tipo == TipoEvento.ACESSIBILIDADE_RELIGADA
    }?.tipo == TipoEvento.ACESSIBILIDADE_DESLIGADA
    val repetido = when (evento.tipo) {
        TipoEvento.ACESSIBILIDADE_DESLIGADA -> desligada
        TipoEvento.ACESSIBILIDADE_RELIGADA -> !desligada
        else -> false
    }
    return if (repetido) lista else (lista + evento).takeLast(MAXIMO_EVENTOS)
}

fun historicoParaTexto(lista: List<Evento>): String = lista.joinToString(";") { "${it.tipo.name}:${it.quandoEpochMs}" }

/** Item inválido ou de tipo desconhecido é ignorado. */
fun historicoDeTexto(texto: String): List<Evento> = texto.split(";").mapNotNull { item ->
    val partes = item.split(":")
    if (partes.size != 2) return@mapNotNull null
    val tipo = TipoEvento.entries.find { it.name == partes[0] } ?: return@mapNotNull null
    partes[1].toLongOrNull()?.let { Evento(tipo, it) }
}.takeLast(MAXIMO_EVENTOS)

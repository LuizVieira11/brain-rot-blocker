package com.luizvieira11.brainrotblocker.regras

import com.luizvieira11.brainrotblocker.deteccao.AppAlvo
import com.luizvieira11.brainrotblocker.deteccao.Saude
import com.luizvieira11.brainrotblocker.deteccao.desbloquearQuebrado
import com.luizvieira11.brainrotblocker.deteccao.monitoraSaude
import com.luizvieira11.brainrotblocker.sites.listaPessoalDeTexto
import com.luizvieira11.brainrotblocker.sites.provedor

/** RN-02: os padrões dos apps instalados; o TikTok vem marcado mesmo sem estar. */
fun preSelecao(instalados: Set<AppAlvo>): Set<Recurso> =
    RECURSOS_FIXOS.filter { recurso -> recurso == Recurso.TIKTOK_APP || instalados.any { recurso in it.recursos } }
        .toSet()

/** RN-03. */
fun contarItens(recursos: Set<Recurso>): Int = AppAlvo.entries.sumOf { app ->
    if (app.appInteiro in recursos) 1 else app.recursos.count { it in recursos }
}

data class Chave(val ligada: Boolean, val habilitada: Boolean)

/** RN-04: com o app inteiro, as outras chaves aparecem ligadas e travadas; o conjunto guarda o que eram. */
fun chaveVisivel(recursos: Set<Recurso>, recurso: Recurso): Chave {
    val inteiro = AppAlvo.entries.first { recurso in it.recursos }.appInteiro
    if (recurso != inteiro && inteiro in recursos) return Chave(ligada = true, habilitada = false)
    return Chave(ligada = recurso in recursos, habilitada = true)
}

/** RN-04 e RN-10: ligar o Explorar começa em "Só busca". */
fun ConfigBloqueio.alternar(recurso: Recurso): ConfigBloqueio = when {
    !chaveVisivel(recursos, recurso).habilitada -> this
    recurso in recursos -> copy(recursos = recursos - recurso)
    recurso == Recurso.IG_EXPLORAR -> copy(recursos = recursos + recurso, modoExplorar = ModoExplorar.SO_BUSCA)
    else -> copy(recursos = recursos + recurso)
}

/** RN-21: o relógio escolhe qualquer minuto. */
fun arredondarMinuto(minuto: Int): Int = minuto - minuto % 5

/** RN-23: botões menos e mais. */
fun ajustarLimite(minutos: Int, passos: Int): Int = (minutos + passos * 5).coerceIn(5, 240)

/** RN-13 e RN-16: a marca só vale para a versão que ainda está instalada. */
fun appsQuebrados(
    recursos: Set<Recurso>,
    saude: Map<AppAlvo, Saude>,
    versaoInstalada: (AppAlvo) -> Long?,
): List<AppAlvo> = AppAlvo.entries.filter { app ->
    val marca = saude[app]
    marca != null && marca.quebrada && monitoraSaude(recursos, app) && marca.versionCode == versaoInstalada(app)
}

/** RN-16. */
fun desbloquear(
    recursos: Set<Recurso>,
    saude: Map<AppAlvo, Saude>,
    versaoInstalada: (AppAlvo) -> Long?,
    app: AppAlvo,
): Set<Recurso> = if (app in appsQuebrados(recursos, saude, versaoInstalada)) {
    desbloquearQuebrado(recursos, saude, app)
} else {
    recursos
}

/* Persistência (spec 6.2, RN-33): uma chave por campo, em texto. */
fun ConfigBloqueio.paraMapa(): Map<String, String> = mapOf(
    "recursos" to recursos.joinToString(",") { it.name },
    "modoExplorar" to modoExplorar.name,
    "modo" to modo.name,
    "faixas" to faixas.joinToString(";") { faixa ->
        "${faixa.inicioMin}-${faixa.fimMin}-" + faixa.dias.joinToString(",") { it.name }
    },
    "limiteMin" to limiteMin.toString(),
    "diasLimite" to diasLimite.joinToString(",") { it.name },
    "protecaoLigada" to protecaoLigada.toString(),
    "pausas" to pausas.porDuracao.entries.joinToString(",") { "${it.key}:${it.value}" },
    "pausasSemLimite" to pausas.semLimite.toString(),
    "metodoSites" to metodoSites.name,
    "provedorId" to provedorId,
    "listaPessoal" to listaPessoal.joinToString(","),
)

private inline fun <reified T : Enum<T>> nomes(texto: String): Set<T> =
    texto.split(",").mapNotNull { nome -> enumValues<T>().find { it.name == nome } }.toSet()

private fun faixaDeTexto(texto: String): Faixa? {
    val partes = texto.split("-")
    if (partes.size != 3) return null
    val inicio = partes[0].toIntOrNull() ?: return null
    val fim = partes[1].toIntOrNull() ?: return null
    return Faixa(inicio, fim, nomes<DiaSemana>(partes[2])).takeIf(::faixaValida)
}

/** "5:1,15:1,30:1"; nulo se faltar duração ou passar do teto. */
private fun cotaDeTexto(texto: String): Map<Int, Int>? {
    val pares = texto.split(",").map { par ->
        val (minutos, vezes) = par.split(":").takeIf { it.size == 2 } ?: return null
        (minutos.toIntOrNull() ?: return null) to (vezes.toIntOrNull() ?: return null)
    }
    return pares.toMap().takeIf { pares.size == it.size && cotaValida(CotaPausas(it)) }
}

/** Nulo é primeiro uso; "recursos" vazio é uma config sem nada marcado. */
fun configDeMapa(mapa: Map<String, String>): ConfigBloqueio? {
    val recursos = mapa["recursos"] ?: return null
    val padrao = ConfigBloqueio(nomes<Recurso>(recursos))
    return padrao.copy(
        modoExplorar = ModoExplorar.entries.find { it.name == mapa["modoExplorar"] } ?: padrao.modoExplorar,
        modo = Modo.entries.find { it.name == mapa["modo"] } ?: padrao.modo,
        faixas = mapa["faixas"].orEmpty().split(";").mapNotNull(::faixaDeTexto).take(MAX_FAIXAS),
        limiteMin = mapa["limiteMin"]?.toIntOrNull()?.takeIf { limiteValido(it, padrao.diasLimite) }
            ?: padrao.limiteMin,
        diasLimite = mapa["diasLimite"]?.let { nomes<DiaSemana>(it) } ?: padrao.diasLimite,
        protecaoLigada = mapa["protecaoLigada"] != "false",
        pausas = CotaPausas(
            porDuracao = mapa["pausas"]?.let(::cotaDeTexto) ?: padrao.pausas.porDuracao,
            semLimite = mapa["pausasSemLimite"] == "true",
        ),
        metodoSites = MetodoSites.entries.find { it.name == mapa["metodoSites"] } ?: padrao.metodoSites,
        provedorId = provedor(mapa["provedorId"].orEmpty()).id,
        listaPessoal = listaPessoalDeTexto(mapa["listaPessoal"].orEmpty()),
    )
}

/** RN-61. */
fun temaParaMapa(tema: Tema): Map<String, String> = mapOf("tema" to tema.name)

fun temaDeMapa(mapa: Map<String, String>): Tema = Tema.entries.find { it.name == mapa["tema"] } ?: Tema.SISTEMA

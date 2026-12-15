package com.luizvieira11.brainrotblocker.regras

import com.luizvieira11.brainrotblocker.deteccao.AppAlvo
import com.luizvieira11.brainrotblocker.sites.EstadoDns
import com.luizvieira11.brainrotblocker.sites.EstadoSites

private const val PASSO_FAIXA_MS = 5 * MINUTO_MS
private const val PASSOS_EM_8_DIAS = 8 * 24 * 12

/** RN-32: [habilitados] é `ENABLED_ACCESSIBILITY_SERVICES`, "pacote/classe" separados por ':'. */
fun servicoLigado(habilitados: String?, pacote: String, classe: String): Boolean {
    val nomes = listOf("$pacote/$classe", "$pacote/${classe.removePrefix(pacote)}")
    return habilitados.orEmpty().split(':').any { item -> nomes.any { it.equals(item, ignoreCase = true) } }
}

sealed interface Problema {
    data object Acessibilidade : Problema
    data class Quebrada(val app: AppAlvo) : Problema
    data class Sites(
        val navegadores: Boolean,
        val metodo: MetodoSites = MetodoSites.DNS_PRIVADO,
        val conflitoDns: Boolean = false,
    ) : Problema
    data object Bateria : Problema
}

enum class EstadoGeral { PROTEGIDO, PARCIAL, DESLIGADO }

/** RN-63, na ordem em que o Início lista. */
fun problemas(
    acessibilidadeLigada: Boolean,
    quebrados: List<AppAlvo>,
    bateriaOtimizada: Boolean,
    sites: Problema.Sites? = null,
): List<Problema> =
    buildList {
        if (!acessibilidadeLigada) add(Problema.Acessibilidade)
        quebrados.forEach { add(Problema.Quebrada(it)) }
        if (sites != null) add(sites)
        if (bateriaOtimizada) add(Problema.Bateria)
    }

/** RN-63. [navegadores]: a RN-58 está ativa. Sem rede não se conclui: vale o último estado. */
fun problemaSites(
    metodo: MetodoSites,
    dns: EstadoDns,
    sites: EstadoSites,
    navegadores: Boolean,
    vpnAtiva: Boolean = false,
    conflitoDns: Boolean = false,
): Problema.Sites? = when (metodo) {
    MetodoSites.NENHUM -> null
    MetodoSites.DNS_PRIVADO -> {
        val desligado = when (dns) {
            EstadoDns.VERIFICADO -> false
            EstadoDns.SEM_REDE -> sites.desligadoPorFora
            else -> true
        }
        if (desligado) Problema.Sites(navegadores, MetodoSites.DNS_PRIVADO) else null
    }
    MetodoSites.VPN_LOCAL -> when {
        !vpnAtiva -> Problema.Sites(navegadores, MetodoSites.VPN_LOCAL)
        conflitoDns -> Problema.Sites(navegadores, MetodoSites.VPN_LOCAL, conflitoDns = true)
        else -> null
    }
}

/** RN-32 e RN-63. */
fun estadoGeral(problemas: List<Problema>): EstadoGeral = when {
    Problema.Acessibilidade in problemas -> EstadoGeral.DESLIGADO
    problemas.isEmpty() -> EstadoGeral.PROTEGIDO
    else -> EstadoGeral.PARCIAL
}

/** Quando o "Em horários" passa de ativo a inativo, ou o contrário (RN-21, RN-22). Nulo: não muda. */
// shortcut: usa o fuso de agora na semana toda; na virada do horário de verão o texto pode errar 1 h.
fun proximaMudanca(faixas: List<Faixa>, agoraEpochMs: Long, offsetFusoMin: Int): DataLocal? {
    fun vale(local: DataLocal) = faixas.any { faixaVale(it, local) }
    val agoraVale = vale(dataLocal(agoraEpochMs, offsetFusoMin))
    val offsetMs = offsetFusoMin * MINUTO_MS
    val primeiro = ((agoraEpochMs + offsetMs).floorDiv(PASSO_FAIXA_MS) + 1) * PASSO_FAIXA_MS - offsetMs
    return (0 until PASSOS_EM_8_DIAS).asSequence()
        .map { dataLocal(primeiro + it * PASSO_FAIXA_MS, offsetFusoMin) }
        .firstOrNull { vale(it) != agoraVale }
}

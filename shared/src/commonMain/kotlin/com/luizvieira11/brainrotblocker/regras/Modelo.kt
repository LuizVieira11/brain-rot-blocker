package com.luizvieira11.brainrotblocker.regras

import com.luizvieira11.brainrotblocker.sites.PROVEDOR_PADRAO

sealed interface Alvo {
    data object Navegador : Alvo
}

enum class Recurso : Alvo { YT_SHORTS, YT_APP, IG_REELS, IG_EXPLORAR, IG_PARA_VOCE, IG_APP, TIKTOK_APP }

/** RN-10. */
enum class ModoExplorar { SO_BUSCA, TUDO }

sealed interface Acao {
    data object Nenhuma : Acao
    data class Inicio(val alvo: Alvo) : Acao
    data class Voltar(val alvo: Alvo) : Acao

    /** `indice`: qual dos nós visíveis com esse ID. */
    data class Clicar(val viewId: String, val alvo: Alvo, val indice: Int = 0) : Acao
}

enum class DiaSemana { SEG, TER, QUA, QUI, SEX, SAB, DOM }

/** RN-20. */
enum class Modo { SEMPRE, HORARIOS, LIMITE_DIARIO }

/** RN-21: minutos do dia; início inclusivo, fim exclusivo. */
data class Faixa(val inicioMin: Int, val fimMin: Int, val dias: Set<DiaSemana>)

/** RN-27: minutos → pausas por dia. */
data class CotaPausas(
    val porDuracao: Map<Int, Int> = DURACOES_PAUSA_MIN.associateWith { 1 },
    val semLimite: Boolean = false,
)

/** RN-50. */
enum class MetodoSites { NENHUM, DNS_PRIVADO, VPN_LOCAL }

/** Um único bloqueio (spec 6.1). */
data class ConfigBloqueio(
    val recursos: Set<Recurso>,
    val modoExplorar: ModoExplorar = ModoExplorar.SO_BUSCA,
    val modo: Modo = Modo.SEMPRE,
    val faixas: List<Faixa> = emptyList(),
    val limiteMin: Int = 30,
    val diasLimite: Set<DiaSemana> = DiaSemana.entries.toSet(),
    val protecaoLigada: Boolean = true,
    val pausas: CotaPausas = CotaPausas(),
    val metodoSites: MetodoSites = MetodoSites.NENHUM,
    val provedorId: String = PROVEDOR_PADRAO,
    val listaPessoal: List<String> = emptyList(),
)

/** RN-61. */
enum class Tema { SISTEMA, CLARO, ESCURO }

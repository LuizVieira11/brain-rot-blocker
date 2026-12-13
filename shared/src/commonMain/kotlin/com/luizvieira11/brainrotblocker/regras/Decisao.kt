package com.luizvieira11.brainrotblocker.regras

import com.luizvieira11.brainrotblocker.deteccao.AppAlvo
import com.luizvieira11.brainrotblocker.deteccao.Tela
import com.luizvieira11.brainrotblocker.deteccao.appDoPacote

// shortcut: configuração fixa; as telas da Etapa 7 substituem.
val RECURSOS_FIXOS: Set<Recurso> = setOf(Recurso.TIKTOK_APP, Recurso.YT_SHORTS, Recurso.IG_REELS)

/** RN-10 e RN-11 desligados de fábrica; [chaves] são os arquivos que os ligam para teste. */
// shortcut: chaves de arquivo no debug até as telas da Etapa 7.
fun configuracaoDeTeste(debug: Boolean, chaves: Set<String>): Pair<Set<Recurso>, ModoExplorar> {
    if (!debug) return RECURSOS_FIXOS to ModoExplorar.SO_BUSCA
    val tudo = "ig_explorar_tudo" in chaves
    val extras = buildSet {
        if (tudo || "ig_explorar" in chaves) add(Recurso.IG_EXPLORAR)
        if ("ig_para_voce" in chaves) add(Recurso.IG_PARA_VOCE)
    }
    return RECURSOS_FIXOS + extras to if (tudo) ModoExplorar.TUDO else ModoExplorar.SO_BUSCA
}

/** RN-25: tela de item marcado; no app inteiro, qualquer tela dele. */
fun telaContavel(recursos: Set<Recurso>, pacote: String, tela: Tela, temLogo: Boolean = true): Boolean {
    val app = appDoPacote(pacote) ?: return false
    if (app.appInteiro in recursos) return true
    val recurso = when (tela) {
        Tela.YT_SHORTS_PLAYER -> Recurso.YT_SHORTS
        Tela.IG_REELS_ABA, Tela.IG_REELS_VISUALIZADOR -> Recurso.IG_REELS
        Tela.IG_EXPLORAR_GRADE -> Recurso.IG_EXPLORAR
        // O menu também é classificado como feed e o ID dele é genérico: só o logo conta.
        Tela.IG_FEED_PARA_VOCE -> Recurso.IG_PARA_VOCE.takeIf { temLogo }
        else -> null
    }
    return recurso != null && recurso in app.recursos && recurso in recursos
}

/** RN-20: o que o serviço usa até a Etapa 7; as chaves de modo só valem no debug. */
// shortcut: chaves de arquivo no debug até as telas da Etapa 7.
fun configBloqueioDeTeste(debug: Boolean, chaves: Set<String>): ConfigBloqueio {
    val (recursos, modoExplorar) = configuracaoDeTeste(debug, chaves)
    val config = ConfigBloqueio(recursos, modoExplorar)
    return when {
        !debug -> config
        "modo_limite" in chaves -> config.copy(modo = Modo.LIMITE_DIARIO, limiteMin = 5)
        "modo_horarios" in chaves -> config.copy(
            modo = Modo.HORARIOS,
            faixas = listOf(Faixa(22 * 60, 2 * 60, DiaSemana.entries.toSet())),
        )
        else -> config
    }
}

/** Arquivos que o serviço aplica uma vez e apaga. */
val CHAVES_DE_USO_UNICO = setOf("retomar", "pausar_5", "pausar_15", "pausar_30")

/** RN-27, só no debug; pausa recusada deixa o estado como está. */
fun aplicarChaves(debug: Boolean, chaves: Set<String>, tempo: EstadoTempo, hoje: Long): EstadoTempo {
    if (!debug) return tempo
    val retomado = if ("retomar" in chaves) retomar(tempo) else tempo
    val minutos = DURACOES_PAUSA_MIN.firstOrNull { "pausar_$it" in chaves } ?: return retomado
    return pausar(retomado, minutos, hoje) ?: retomado
}

const val INTERVALO_MINIMO_ACAO_MS = 400L

const val JANELA_VOLTAS_MS = 1500L

data class EstadoSaida(val voltasMs: List<Long> = emptyList(), val ultimaAcaoMs: Long? = null)

/** RN-06: voltar; na terceira classificação em 1,5 s, tela inicial. Uma ação a cada 400 ms. */
fun resolverSaida(estado: EstadoSaida, acao: Acao, agoraMs: Long): Pair<Acao, EstadoSaida> {
    // Tela liberada recomeça a contagem de voltas; o descarte pela trava não.
    if (acao == Acao.Nenhuma) return acao to estado.copy(voltasMs = emptyList())
    if (!podeAgir(agoraMs, estado.ultimaAcaoMs)) return Acao.Nenhuma to estado
    if (acao !is Acao.Voltar) return acao to EstadoSaida(ultimaAcaoMs = agoraMs)

    val recentes = estado.voltasMs.filter { agoraMs - it <= JANELA_VOLTAS_MS }
    return if (recentes.size >= 2) {
        Acao.Inicio(acao.alvo) to EstadoSaida(ultimaAcaoMs = agoraMs)
    } else {
        acao to EstadoSaida(recentes + agoraMs, agoraMs)
    }
}

/** RN-07 antes da RN-05: app inteiro ligado vai direto para a tela inicial. */
fun decidir(
    recursos: Set<Recurso>,
    pacote: String,
    tela: Tela = Tela.DESCONHECIDA,
    videoTrocado: Boolean = false,
    acaoExplorar: Acao = Acao.Nenhuma,
    acaoParaVoce: Acao = Acao.Nenhuma,
): Acao {
    val app = appDoPacote(pacote) ?: return Acao.Nenhuma
    return when {
        app.appInteiro in recursos -> Acao.Inicio(app.appInteiro)
        tela == Tela.YT_SHORTS_PLAYER && Recurso.YT_SHORTS in recursos -> Acao.Voltar(Recurso.YT_SHORTS)
        tela == Tela.IG_REELS_ABA && Recurso.IG_REELS in recursos -> Acao.Voltar(Recurso.IG_REELS)
        tela == Tela.IG_REELS_VISUALIZADOR && videoTrocado && Recurso.IG_REELS in recursos ->
            Acao.Voltar(Recurso.IG_REELS)
        tela == Tela.IG_EXPLORAR_GRADE && Recurso.IG_EXPLORAR in recursos -> acaoExplorar
        tela == Tela.IG_FEED_PARA_VOCE && Recurso.IG_PARA_VOCE in recursos -> acaoParaVoce
        else -> Acao.Nenhuma
    }
}

const val ASSENTAMENTO_MS = 250L

const val JANELA_EVENTOS_MS = 250L

/** RN-12: o primeiro evento depois de um período parado lê na hora; os da mesma janela esperam o fim dela. */
fun atrasoLeitura(agoraMs: Long, ultimaLeituraMs: Long?): Long =
    if (ultimaLeituraMs == null) 0 else (ultimaLeituraMs + JANELA_EVENTOS_MS - agoraMs).coerceAtLeast(0)

/** RN-06: a tela lida logo depois de uma ação ainda pode ser a anterior; essa leitura é descartada. */
fun leituraVale(inicioLeituraMs: Long, ultimaAcaoMs: Long?): Boolean =
    ultimaAcaoMs == null || inicioLeituraMs - ultimaAcaoMs >= ASSENTAMENTO_MS

/** RN-06: trava contra laço. */
fun podeAgir(agoraMs: Long, ultimaAcaoMs: Long?): Boolean =
    ultimaAcaoMs == null || agoraMs - ultimaAcaoMs >= INTERVALO_MINIMO_ACAO_MS

/** RN-07: só o app inteiro, e só onde o Android ainda deixa (9 a 13). */
fun encerraProcesso(acao: Acao, sdkInt: Int): Boolean =
    sdkInt in 28..33 && acao is Acao.Inicio && AppAlvo.entries.any { it.appInteiro == acao.alvo }

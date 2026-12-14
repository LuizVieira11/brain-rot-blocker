package com.luizvieira11.brainrotblocker.regras

import com.luizvieira11.brainrotblocker.deteccao.AppAlvo
import com.luizvieira11.brainrotblocker.deteccao.Tela
import com.luizvieira11.brainrotblocker.deteccao.appDoPacote
import com.luizvieira11.brainrotblocker.sites.EstadoSites

/** RN-02: os recursos padrão, com todos os apps instalados. */
val RECURSOS_FIXOS: Set<Recurso> = setOf(Recurso.TIKTOK_APP, Recurso.YT_SHORTS, Recurso.IG_REELS)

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

/** RN-58: avaliada à parte da vigência (RN-28); horários e pausa não a afetam. */
fun navegadoresBloqueados(temSenha: Boolean, metodo: MetodoSites, sites: EstadoSites): Boolean =
    temSenha && metodo != MetodoSites.NENHUM && sites.jaFuncionou && sites.desligadoPorFora

/** RN-58 e RN-59: só o conjunto recebido diz o que é navegador. */
fun acaoNavegador(pacote: String, navegadores: Set<String>, ativa: Boolean): Acao =
    if (ativa && pacote in navegadores) Acao.Inicio(Alvo.Navegador) else Acao.Nenhuma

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

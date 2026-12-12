package com.luizvieira11.brainrotblocker.deteccao

/*
 * IDs do YouTube 21.18.164, tirados das fixtures.
 * Player: presentes em shorts-aba, shorts-feed, shorts-busca e shorts-link, ausentes de inicio, busca,
 * video e busca-sugestoes (profundidade em shorts-aba):
 *   15 fragment_container_view   (descartado: ID genérico do AndroidX, bloquearia telas de fora do player)
 *   17 reel_watch_fragment_root  (escolhido)
 *   18 nerd_stats_container, reel_player_underlay, reel_scrim_shorts_while_top, reel_watch_player,
 *      reel_watch_refresher; 19 a 27 outros reel_* e player_overlay.
 * reel_time_bar não serve: aparece também na busca.
 * Seguras: results (inicio e busca), watch_panel (video), search_edit_text (busca-sugestoes).
 */
private const val ID = "com.google.android.youtube:id/"

internal val ASSINATURAS_PLAYER_SHORTS: Set<String> = setOf("${ID}reel_watch_fragment_root")

internal val ASSINATURAS_YT_SEGURA: Set<String> =
    setOf("${ID}results", "${ID}watch_panel", "${ID}search_edit_text")

/*
 * Instagram 458.0.0.58.163, tirado das fixtures.
 * Nenhum ID é exclusivo da aba Reels: o visualizador aberto pelo feed ou pelo Explorar tem os mesmos clips_*.
 * O sinal da aba é o próprio nó clips_tab (barra de abas) selecionado. O visualizador (RN-09) é o pager de vídeos
 * sem a barra. Busca e stories não têm nenhum dos dois e ficam desconhecidos.
 */
private const val IG_CLIPS_TAB = "com.instagram.android:id/clips_tab"
private const val IG_PAGER_VIDEOS = "com.instagram.android:id/clips_viewer_view_pager"

/** IDs que o classificador usa; o serviço procura só estes (RN-12). */
val IDS_CLASSIFICADOR: Set<String> =
    ASSINATURAS_PLAYER_SHORTS + ASSINATURAS_YT_SEGURA + IG_CLIPS_TAB + IG_PAGER_VIDEOS

/** Só os IDs do app em primeiro plano (RN-12). */
fun idsClassificador(pacote: String): Set<String> =
    IDS_CLASSIFICADOR.filterTo(mutableSetOf()) { it.startsWith("$pacote:id/") }

/** Árvore só com os nós dos IDs conhecidos achados na tela. */
fun arvorePodada(pacote: String, idsAchados: Set<String>, idsSelecionados: Set<String> = emptySet()): NoTela =
    NoTela(
        pacote, "", null, null, null, false, false,
        idsAchados.map { NoTela(pacote, "", it, null, null, it in idsSelecionados, false, emptyList()) },
    )

/**
 * RN-12: consulta os IDs do app e para assim que a tela já é bloqueada. [consultar] devolve null se o ID não
 * está visível, senão se está selecionado. A parada só vale porque as regras de bloqueio do [classificar]
 * vêm antes das de tela segura e não exigem ausência de outro ID.
 */
fun classificarPorIds(pacote: String, consultar: (String) -> Boolean?): Tela {
    val achados = mutableSetOf<String>()
    val selecionados = mutableSetOf<String>()
    var tela = Tela.DESCONHECIDA
    for (id in idsClassificador(pacote)) {
        val selecionado = consultar(id) ?: continue
        achados += id
        if (selecionado) selecionados += id
        tela = classificar(arvorePodada(pacote, achados, selecionados))
        if (tela == Tela.YT_SHORTS_PLAYER || tela == Tela.IG_REELS_ABA) break
    }
    return tela
}

fun classificar(raiz: NoTela): Tela = when (appDoPacote(raiz.pacote)) {
    AppAlvo.YOUTUBE -> when {
        raiz.tem(ASSINATURAS_PLAYER_SHORTS) -> Tela.YT_SHORTS_PLAYER
        raiz.tem(ASSINATURAS_YT_SEGURA) -> Tela.YT_SEGURA
        else -> Tela.DESCONHECIDA
    }
    AppAlvo.INSTAGRAM -> when {
        raiz.temSelecionado(IG_CLIPS_TAB) -> Tela.IG_REELS_ABA
        raiz.tem(setOf(IG_CLIPS_TAB)) -> Tela.IG_SEGURA
        raiz.tem(setOf(IG_PAGER_VIDEOS)) -> Tela.IG_REELS_VISUALIZADOR
        else -> Tela.DESCONHECIDA
    }
    else -> Tela.DESCONHECIDA
}

private fun NoTela.tem(ids: Set<String>): Boolean = viewId in ids || filhos.any { it.tem(ids) }

private fun NoTela.temSelecionado(id: String): Boolean =
    (viewId == id && selecionado) || filhos.any { it.temSelecionado(id) }

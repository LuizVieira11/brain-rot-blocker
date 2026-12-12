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

/** IDs que o classificador usa; o serviço procura só estes (RN-12). */
val IDS_CLASSIFICADOR: Set<String> = ASSINATURAS_PLAYER_SHORTS + ASSINATURAS_YT_SEGURA

/** Árvore só com os nós dos IDs conhecidos achados na tela. */
fun arvorePodada(pacote: String, idsAchados: Set<String>): NoTela =
    NoTela(
        pacote, "", null, null, null, false, false,
        idsAchados.map { NoTela(pacote, "", it, null, null, false, false, emptyList()) },
    )

fun classificar(raiz: NoTela): Tela = when {
    raiz.pacote !in AppAlvo.YOUTUBE.pacotes -> Tela.DESCONHECIDA
    raiz.tem(ASSINATURAS_PLAYER_SHORTS) -> Tela.YT_SHORTS_PLAYER
    raiz.tem(ASSINATURAS_YT_SEGURA) -> Tela.YT_SEGURA
    else -> Tela.DESCONHECIDA
}

private fun NoTela.tem(ids: Set<String>): Boolean = viewId in ids || filhos.any { it.tem(ids) }

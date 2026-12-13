package com.luizvieira11.brainrotblocker.deteccao

data class NoTela(
    val pacote: String,
    val classe: String,
    val viewId: String?,
    val texto: String?,
    val descricao: String?,
    val selecionado: Boolean,
    val rolavel: Boolean,
    val filhos: List<NoTela>,
)

enum class Tela {
    YT_SHORTS_PLAYER, YT_SEGURA, IG_REELS_ABA, IG_REELS_VISUALIZADOR, IG_SEGURA,
    IG_EXPLORAR_GRADE, IG_FEED_PARA_VOCE, DESCONHECIDA,
}

/** RN-14: só build debug com a chave de desenvolvedor ligada exporta a árvore. */
fun exportaArvore(debug: Boolean, chaveLigada: Boolean): Boolean = debug && chaveLigada

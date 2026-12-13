package com.luizvieira11.brainrotblocker.regras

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

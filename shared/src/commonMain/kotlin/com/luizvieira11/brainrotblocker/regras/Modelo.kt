package com.luizvieira11.brainrotblocker.regras

sealed interface Alvo {
    data object Navegador : Alvo
}

enum class Recurso : Alvo { YT_SHORTS, YT_APP, IG_REELS, IG_EXPLORAR, IG_PARA_VOCE, IG_APP, TIKTOK_APP }

// Clicar entra na Etapa 5.
sealed interface Acao {
    data object Nenhuma : Acao
    data class Inicio(val alvo: Alvo) : Acao
    data class Voltar(val alvo: Alvo) : Acao
}

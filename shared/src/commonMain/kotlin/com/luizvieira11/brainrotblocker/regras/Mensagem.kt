package com.luizvieira11.brainrotblocker.regras

import brainrotblocker.shared.generated.resources.Res
import brainrotblocker.shared.generated.resources.alvo_ig_app
import brainrotblocker.shared.generated.resources.alvo_ig_explorar
import brainrotblocker.shared.generated.resources.alvo_ig_para_voce
import brainrotblocker.shared.generated.resources.alvo_ig_reels
import brainrotblocker.shared.generated.resources.alvo_navegador
import brainrotblocker.shared.generated.resources.alvo_tiktok_app
import brainrotblocker.shared.generated.resources.alvo_yt_app
import brainrotblocker.shared.generated.resources.alvo_yt_shorts
import brainrotblocker.shared.generated.resources.aviso_um_minuto
import brainrotblocker.shared.generated.resources.mensagem_bloqueio
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString

internal fun nomeDoAlvo(alvo: Alvo): StringResource = when (alvo) {
    Recurso.YT_SHORTS -> Res.string.alvo_yt_shorts
    Recurso.YT_APP -> Res.string.alvo_yt_app
    Recurso.IG_REELS -> Res.string.alvo_ig_reels
    Recurso.IG_EXPLORAR -> Res.string.alvo_ig_explorar
    Recurso.IG_PARA_VOCE -> Res.string.alvo_ig_para_voce
    Recurso.IG_APP -> Res.string.alvo_ig_app
    Recurso.TIKTOK_APP -> Res.string.alvo_tiktok_app
    Alvo.Navegador -> Res.string.alvo_navegador
}

/** RN-15. */
suspend fun textoMensagem(alvo: Alvo): String =
    getString(Res.string.mensagem_bloqueio, getString(nomeDoAlvo(alvo)))

/** RN-24, A-10. */
suspend fun textoAvisoUmMinuto(): String = getString(Res.string.aviso_um_minuto)

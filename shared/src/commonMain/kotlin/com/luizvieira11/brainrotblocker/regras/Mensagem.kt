package com.luizvieira11.brainrotblocker.regras

import brainrotblocker.shared.generated.resources.Res
import brainrotblocker.shared.generated.resources.admin_desativado_texto
import brainrotblocker.shared.generated.resources.admin_desativado_titulo
import brainrotblocker.shared.generated.resources.alvo_ig_app
import brainrotblocker.shared.generated.resources.alvo_ig_explorar
import brainrotblocker.shared.generated.resources.alvo_ig_para_voce
import brainrotblocker.shared.generated.resources.alvo_ig_reels
import brainrotblocker.shared.generated.resources.alvo_navegador
import brainrotblocker.shared.generated.resources.alvo_tiktok_app
import brainrotblocker.shared.generated.resources.alvo_yt_app
import brainrotblocker.shared.generated.resources.alvo_yt_shorts
import brainrotblocker.shared.generated.resources.aviso_navegadores_texto
import brainrotblocker.shared.generated.resources.aviso_um_minuto
import brainrotblocker.shared.generated.resources.aviso_um_minuto_pausa
import brainrotblocker.shared.generated.resources.sites_desligado_texto
import brainrotblocker.shared.generated.resources.sites_desligado_titulo
import brainrotblocker.shared.generated.resources.canal_avisos
import brainrotblocker.shared.generated.resources.canal_pausa
import brainrotblocker.shared.generated.resources.canal_vpn
import brainrotblocker.shared.generated.resources.notif_um_minuto_limite_texto
import brainrotblocker.shared.generated.resources.notif_um_minuto_limite_titulo
import brainrotblocker.shared.generated.resources.notif_um_minuto_pausa_texto
import brainrotblocker.shared.generated.resources.notif_um_minuto_pausa_titulo
import brainrotblocker.shared.generated.resources.vpn_conflito_dns_inicio_texto
import brainrotblocker.shared.generated.resources.vpn_conflito_dns_inicio_titulo
import brainrotblocker.shared.generated.resources.vpn_derrubada_texto
import brainrotblocker.shared.generated.resources.vpn_derrubada_titulo
import brainrotblocker.shared.generated.resources.vpn_notif_texto
import brainrotblocker.shared.generated.resources.vpn_notif_titulo
import brainrotblocker.shared.generated.resources.pausado_ate
import brainrotblocker.shared.generated.resources.retomar
import brainrotblocker.shared.generated.resources.senha_foi_removida
import brainrotblocker.shared.generated.resources.senha_removida_texto
import brainrotblocker.shared.generated.resources.mensagem_bloqueio
import brainrotblocker.shared.generated.resources.quebrada_texto
import brainrotblocker.shared.generated.resources.quebrada_titulo
import com.luizvieira11.brainrotblocker.deteccao.AppAlvo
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

data class TextoNotificacao(val canal: String, val titulo: String, val texto: String)

/** RN-13, DESIGN 4.10. */
suspend fun textoQuebrada(app: AppAlvo): TextoNotificacao = TextoNotificacao(
    getString(Res.string.canal_avisos),
    getString(Res.string.quebrada_titulo, getString(nomeDoAlvo(app.appInteiro))),
    getString(Res.string.quebrada_texto),
)

/** RN-44. */
suspend fun textoSenhaRemovida(): TextoNotificacao = TextoNotificacao(
    getString(Res.string.canal_avisos),
    getString(Res.string.senha_foi_removida),
    getString(Res.string.senha_removida_texto),
)

/** RN-53 e RN-58. */
suspend fun textoSitesDesligado(navegadores: Boolean): TextoNotificacao = TextoNotificacao(
    getString(Res.string.canal_avisos),
    getString(Res.string.sites_desligado_titulo),
    getString(if (navegadores) Res.string.aviso_navegadores_texto else Res.string.sites_desligado_texto),
)

/** RN-56 e RN-58. */
suspend fun textoVpnDerrubada(navegadores: Boolean): TextoNotificacao = TextoNotificacao(
    getString(Res.string.canal_avisos),
    getString(Res.string.vpn_derrubada_titulo),
    getString(if (navegadores) Res.string.aviso_navegadores_texto else Res.string.vpn_derrubada_texto),
)

/** Notificação contínua da VPN local. */
suspend fun textoVpnAtiva(): TextoNotificacao = TextoNotificacao(
    getString(Res.string.canal_vpn),
    getString(Res.string.vpn_notif_titulo),
    getString(Res.string.vpn_notif_texto),
)

/** RN-24, A-10. */
suspend fun textoAvisoUmMinuto(): String = getString(Res.string.aviso_um_minuto)

/** RN-27. */
suspend fun textoAvisoUmMinutoPausa(): String = getString(Res.string.aviso_um_minuto_pausa)

/** RN-24. */
suspend fun textoNotificacaoUmMinutoLimite(): TextoNotificacao = TextoNotificacao(
    getString(Res.string.canal_avisos),
    getString(Res.string.notif_um_minuto_limite_titulo),
    getString(Res.string.notif_um_minuto_limite_texto),
)

/** RN-27. */
suspend fun textoNotificacaoUmMinutoPausa(): TextoNotificacao = TextoNotificacao(
    getString(Res.string.canal_avisos),
    getString(Res.string.notif_um_minuto_pausa_titulo),
    getString(Res.string.notif_um_minuto_pausa_texto),
)

/** RN-45. */
suspend fun textoAdminDesativado(): TextoNotificacao = TextoNotificacao(
    getString(Res.string.canal_avisos),
    getString(Res.string.admin_desativado_titulo),
    getString(Res.string.admin_desativado_texto),
)

/** RN-56 e RN-58: DNS Privado estrito contornando VPN local. */
suspend fun textoVpnConflitoDns(navegadores: Boolean): TextoNotificacao = TextoNotificacao(
    getString(Res.string.canal_avisos),
    getString(Res.string.vpn_conflito_dns_inicio_titulo),
    getString(if (navegadores) Res.string.aviso_navegadores_texto else Res.string.vpn_conflito_dns_inicio_texto),
)

data class TextoPausa(val canal: String, val titulo: String, val acao: String)

/** DESIGN 5.5: a notificação contínua da pausa. */
suspend fun textoPausa(fim: String): TextoPausa = TextoPausa(
    getString(Res.string.canal_pausa),
    getString(Res.string.pausado_ate, fim),
    getString(Res.string.retomar),
)

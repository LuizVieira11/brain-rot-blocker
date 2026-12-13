package com.luizvieira11.brainrotblocker.deteccao

import com.luizvieira11.brainrotblocker.regras.Acao
import com.luizvieira11.brainrotblocker.regras.JANELA_EVENTOS_MS
import com.luizvieira11.brainrotblocker.regras.Recurso

/** Depois do "Seguindo", o logo só é tocado de novo passado isto. */
const val PRAZO_PARA_VOCE_MS = 5_000L

/** O menu que o app abriu é dele só até aqui; depois pode ser da pessoa. */
const val PRAZO_MENU_MS = ESPERA_CLIQUE_MS + JANELA_EVENTOS_MS

/** RN-11. `desistiuMs`: não tentar de novo nesta visita. `menuFechou`: o menu do app já saiu da tela. */
data class EstadoParaVoce(
    val logoMs: Long? = null,
    val seguindoMs: Long? = null,
    val desistiuMs: Long? = null,
    val menuFechou: Boolean = false,
)

/** RN-11. Os IDs do menu são genéricos e o texto muda com o idioma: "Seguindo" é o primeiro de dois. */
fun indiceSeguindo(itens: Int): Int? = if (itens == 2) 0 else null

/** RN-11. Vence o que passou do prazo; logo tocado sem menu a tempo é desistência. */
fun observarParaVoce(estado: EstadoParaVoce, itensMenu: Int, agoraMs: Long): EstadoParaVoce {
    val logo = estado.logoMs?.takeIf { agoraMs - it <= PRAZO_VISITA_MS }
    if (logo != null) {
        val idade = agoraMs - logo
        if (idade > PRAZO_MENU_MS || (itensMenu == 0 && idade >= ESPERA_CLIQUE_MS)) {
            return EstadoParaVoce(desistiuMs = agoraMs)
        }
    }
    val seguindo = estado.seguindoMs?.takeIf { agoraMs - it <= PRAZO_PARA_VOCE_MS }
    return EstadoParaVoce(
        logo,
        seguindo,
        estado.desistiuMs?.takeIf { agoraMs - it <= PRAZO_VISITA_MS }?.let { agoraMs },
        menuFechou = seguindo != null && (estado.menuFechou || itensMenu == 0),
    )
}

/** RN-11. O menu só é mexido se foi o app que o abriu. */
fun acaoParaVoce(estado: EstadoParaVoce, itensMenu: Int, temLogo: Boolean, agoraMs: Long): Acao {
    val fechar = Acao.Voltar(Recurso.IG_PARA_VOCE)
    if (itensMenu == 0) {
        val livre = estado.logoMs == null && estado.seguindoMs == null && estado.desistiuMs == null
        return if (temLogo && livre) Acao.Clicar(IG_LOGO, Recurso.IG_PARA_VOCE) else Acao.Nenhuma
    }
    if (estado.seguindoMs != null) {
        // O menu some com uma animação; só conta como "continua aberto" depois da espera.
        val aindaDoApp = !estado.menuFechou && agoraMs - estado.seguindoMs in ESPERA_CLIQUE_MS..PRAZO_MENU_MS
        return if (aindaDoApp) fechar else Acao.Nenhuma
    }
    val logo = estado.logoMs ?: return Acao.Nenhuma
    val indice = indiceSeguindo(itensMenu)
    return when {
        indice != null -> Acao.Clicar(IG_ITEM_MENU, Recurso.IG_PARA_VOCE, indice)
        agoraMs - logo < ESPERA_CLIQUE_MS -> Acao.Nenhuma
        else -> fechar
    }
}

/** `ok`: o Android aceitou o toque. */
fun registrarParaVoce(estado: EstadoParaVoce, feita: Acao, agoraMs: Long, ok: Boolean): EstadoParaVoce = when {
    feita is Acao.Clicar && feita.viewId == IG_LOGO ->
        if (ok) EstadoParaVoce(logoMs = agoraMs) else EstadoParaVoce(desistiuMs = agoraMs)
    feita is Acao.Clicar && feita.viewId == IG_ITEM_MENU -> EstadoParaVoce(seguindoMs = agoraMs)
    feita is Acao.Voltar && feita.alvo == Recurso.IG_PARA_VOCE -> EstadoParaVoce(desistiuMs = agoraMs)
    else -> estado
}

package com.luizvieira11.brainrotblocker.deteccao

import com.luizvieira11.brainrotblocker.regras.Acao
import com.luizvieira11.brainrotblocker.regras.ModoExplorar
import com.luizvieira11.brainrotblocker.regras.Recurso

/** Sem leitura do Instagram há mais que isto, a visita acabou. */
const val PRAZO_VISITA_MS = 600_000L

/** Tempo que o toque tem para trocar de tela antes de ser dado como falho: 2x o p90 medido (940 ms). */
// shortcut: medido só no emulador (p90 940 ms); aparelho mais lento que 1,9 s dá o toque como falho; medir no Motorola e subir se preciso.
const val ESPERA_CLIQUE_MS = 1_900L

/** RN-10. `cliqueMs`: o app já tocou na busca nesta visita. */
data class EstadoExplorar(val cliqueMs: Long? = null, val vistoMs: Long? = null)

/** RN-10. A aba de busca visível sem seleção encerra a visita; busca e perfil não a mostram. */
fun observarExplorar(estado: EstadoExplorar, buscaSelecionada: Boolean?, agoraMs: Long): EstadoExplorar {
    if (buscaSelecionada == false) return EstadoExplorar()
    val vale = estado.vistoMs != null && agoraMs - estado.vistoMs <= PRAZO_VISITA_MS
    return (if (vale) estado else EstadoExplorar()).copy(vistoMs = agoraMs)
}

/** RN-10. Na grade: toca na busca uma vez; grade de novo (voltar da busca) sai. */
fun acaoExplorar(estado: EstadoExplorar, tela: Tela, modo: ModoExplorar, temCampo: Boolean, agoraMs: Long): Acao {
    if (tela != Tela.IG_EXPLORAR_GRADE) return Acao.Nenhuma
    val sair = Acao.Voltar(Recurso.IG_EXPLORAR)
    return when {
        modo == ModoExplorar.TUDO -> sair
        estado.cliqueMs != null -> if (agoraMs - estado.cliqueMs < ESPERA_CLIQUE_MS) Acao.Nenhuma else sair
        !temCampo -> sair
        else -> Acao.Clicar(IG_CAMPO_BUSCA, Recurso.IG_EXPLORAR)
    }
}

fun registrarExplorar(estado: EstadoExplorar, feita: Acao, agoraMs: Long): EstadoExplorar = when {
    feita is Acao.Clicar && feita.alvo == Recurso.IG_EXPLORAR -> estado.copy(cliqueMs = agoraMs)
    feita is Acao.Voltar && feita.alvo == Recurso.IG_EXPLORAR -> EstadoExplorar()
    else -> estado
}

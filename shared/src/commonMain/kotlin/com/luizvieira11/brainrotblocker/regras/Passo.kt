package com.luizvieira11.brainrotblocker.regras

import com.luizvieira11.brainrotblocker.deteccao.AppAlvo
import com.luizvieira11.brainrotblocker.deteccao.EstadoExplorar
import com.luizvieira11.brainrotblocker.deteccao.EstadoParaVoce
import com.luizvieira11.brainrotblocker.deteccao.IG_ABA_BUSCA
import com.luizvieira11.brainrotblocker.deteccao.IG_CAMPO_BUSCA
import com.luizvieira11.brainrotblocker.deteccao.IG_ITEM_MENU
import com.luizvieira11.brainrotblocker.deteccao.IG_LOGO
import com.luizvieira11.brainrotblocker.deteccao.Tela
import com.luizvieira11.brainrotblocker.deteccao.acaoExplorar
import com.luizvieira11.brainrotblocker.deteccao.acaoParaVoce
import com.luizvieira11.brainrotblocker.deteccao.appDoPacote
import com.luizvieira11.brainrotblocker.deteccao.observarExplorar
import com.luizvieira11.brainrotblocker.deteccao.observarParaVoce
import com.luizvieira11.brainrotblocker.deteccao.registrarExplorar
import com.luizvieira11.brainrotblocker.deteccao.registrarParaVoce

data class EstadoServico(
    val saida: EstadoSaida = EstadoSaida(),
    val explorar: EstadoExplorar = EstadoExplorar(),
    val paraVoce: EstadoParaVoce = EstadoParaVoce(),
)

/**
 * Uma leitura vira no máximo uma ação: observar, decidir, travar (RN-06) e registrar só o que passou.
 * [nos]: para cada ID visível, se cada nó achado está selecionado. [clicar] faz o toque e diz se o
 * Android aceitou: recusa no logo é desistência; os outros toques ficam registrados, para não repetir.
 * Fora de [vigente] (RN-28) nada age e o que se sabia das visitas é esquecido.
 */
fun passo(
    estado: EstadoServico,
    recursos: Set<Recurso>,
    modo: ModoExplorar,
    pacote: String,
    tela: Tela,
    nos: Map<String, List<Boolean>>,
    videoTrocado: Boolean,
    inicioLeituraMs: Long,
    agoraMs: Long,
    vigente: Boolean = true,
    navegador: Acao = Acao.Nenhuma,
    clicar: (Acao.Clicar) -> Boolean = { true },
): Pair<Acao, EstadoServico> {
    // RN-58: vale fora da vigência; no navegador nada mais é observado.
    if (navegador != Acao.Nenhuma) {
        val (feita, saida) = resolverSaida(estado.saida, navegador, agoraMs)
        return feita to estado.copy(saida = saida)
    }
    if (!vigente) {
        return Acao.Nenhuma to EstadoServico(resolverSaida(estado.saida, Acao.Nenhuma, agoraMs).second)
    }
    var explorar = estado.explorar
    var paraVoce = estado.paraVoce
    val itensMenu = nos[IG_ITEM_MENU]?.size ?: 0
    val temLogo = IG_LOGO in nos
    if (appDoPacote(pacote) == AppAlvo.INSTAGRAM) {
        explorar = observarExplorar(explorar, nos[IG_ABA_BUSCA]?.any { it }, inicioLeituraMs)
        paraVoce = observarParaVoce(paraVoce, itensMenu, inicioLeituraMs)
    }
    val acao = decidir(
        recursos,
        pacote,
        tela,
        videoTrocado,
        acaoExplorar(explorar, tela, modo, IG_CAMPO_BUSCA in nos, inicioLeituraMs),
        acaoParaVoce(paraVoce, itensMenu, temLogo, inicioLeituraMs),
    )
    val (feita, saida) = resolverSaida(estado.saida, acao, agoraMs)
    val ok = feita !is Acao.Clicar || clicar(feita)
    return feita to EstadoServico(
        saida,
        registrarExplorar(explorar, feita, agoraMs),
        registrarParaVoce(paraVoce, feita, agoraMs, ok),
    )
}

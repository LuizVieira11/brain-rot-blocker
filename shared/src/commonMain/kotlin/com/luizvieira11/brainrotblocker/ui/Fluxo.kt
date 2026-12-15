package com.luizvieira11.brainrotblocker.ui

import com.luizvieira11.brainrotblocker.deteccao.AppAlvo
import com.luizvieira11.brainrotblocker.regras.ConfigBloqueio
import com.luizvieira11.brainrotblocker.regras.DiaSemana
import com.luizvieira11.brainrotblocker.regras.Faixa
import com.luizvieira11.brainrotblocker.regras.Modo
import com.luizvieira11.brainrotblocker.regras.Recurso
import com.luizvieira11.brainrotblocker.regras.contarItens
import com.luizvieira11.brainrotblocker.regras.faixasValidas
import com.luizvieira11.brainrotblocker.regras.preSelecao

enum class Pagina {
    BOAS_VINDAS, PERMISSOES, DIVULGACAO, PRONTO, O_QUE, QUANDO, INICIO, AJUSTES, SENHA, PEDIR_SENHA, ESQUECI, HISTORICO,
    SITES, DNS, DIVULGACAO_VPN, VPN,
}

/** Navegação por estado (spec 4). [origem]: para onde a divulgação e o pedido de senha devolvem. */
data class Fluxo(
    val pagina: Pagina,
    val primeiroUso: Boolean,
    val origem: Pagina = Pagina.PERMISSOES,
    val recusou: Boolean = false,
    val aceitou: Boolean = false,
    val sitesDe: Pagina = Pagina.AJUSTES,
) {
    fun avancar(): Fluxo = when (pagina) {
        Pagina.BOAS_VINDAS -> copy(pagina = Pagina.PERMISSOES)
        Pagina.PERMISSOES -> copy(pagina = Pagina.PRONTO)
        Pagina.PRONTO -> copy(pagina = Pagina.O_QUE)
        Pagina.O_QUE -> copy(pagina = Pagina.QUANDO)
        // Spec 4.1, passos 6 e 7: sites e senha e só aparece no primeiro uso.
        Pagina.QUANDO -> copy(pagina = if (primeiroUso) Pagina.SITES else Pagina.INICIO)
        Pagina.SITES, Pagina.DNS, Pagina.VPN -> copy(pagina = if (primeiroUso) Pagina.SENHA else sitesDe)
        Pagina.SENHA -> copy(pagina = Pagina.INICIO, primeiroUso = false)
        else -> this
    }

    fun abrirDivulgacao(): Fluxo = copy(pagina = Pagina.DIVULGACAO, origem = pagina)

    /** RN-62. */
    fun recusar(): Fluxo = copy(pagina = origem, recusou = true)

    fun aceitar(): Fluxo = copy(pagina = origem, recusou = false, aceitou = true)

    /** Nulo: sai do app. */
    fun voltar(): Fluxo? {
        val anterior = when (pagina) {
            Pagina.BOAS_VINDAS, Pagina.INICIO -> return null
            Pagina.PERMISSOES -> Pagina.BOAS_VINDAS
            Pagina.DIVULGACAO -> origem
            Pagina.PRONTO -> Pagina.PERMISSOES
            Pagina.O_QUE -> if (primeiroUso) Pagina.PRONTO else Pagina.INICIO
            Pagina.QUANDO -> Pagina.O_QUE
            Pagina.AJUSTES -> Pagina.INICIO
            Pagina.SENHA -> if (primeiroUso) Pagina.SITES else Pagina.AJUSTES
            Pagina.PEDIR_SENHA -> origem
            Pagina.ESQUECI -> Pagina.PEDIR_SENHA
            Pagina.HISTORICO -> Pagina.AJUSTES
            Pagina.SITES -> if (primeiroUso) Pagina.QUANDO else sitesDe
            Pagina.DNS, Pagina.VPN -> Pagina.SITES
            Pagina.DIVULGACAO_VPN -> origem
        }
        return copy(pagina = anterior)
    }

    fun abrirSenha(): Fluxo = copy(pagina = Pagina.SENHA)

    /** RN-41: [origem] é a tela que pediu a senha. */
    fun abrirPedido(): Fluxo = copy(pagina = Pagina.PEDIR_SENHA, origem = pagina)

    fun abrirEsqueci(): Fluxo = copy(pagina = Pagina.ESQUECI)

    fun abrirHistorico(): Fluxo = copy(pagina = Pagina.HISTORICO)

    /** Sites devolve a quem abriu: Início ou Ajustes. */
    fun abrirSites(): Fluxo = copy(pagina = Pagina.SITES, sitesDe = pagina)

    fun abrirDns(): Fluxo = copy(pagina = Pagina.DNS)

    fun abrirVpn(): Fluxo = copy(pagina = Pagina.VPN)

    fun abrirDivulgacaoVpn(): Fluxo = copy(pagina = Pagina.DIVULGACAO_VPN, origem = pagina)

    fun voltarParaSites(): Fluxo = copy(pagina = Pagina.SITES)

    fun editar(): Fluxo = copy(pagina = Pagina.O_QUE)

    fun abrirAjustes(): Fluxo = copy(pagina = Pagina.AJUSTES)
}

fun fluxoInicial(primeiroUso: Boolean): Fluxo =
    Fluxo(if (primeiroUso) Pagina.BOAS_VINDAS else Pagina.INICIO, primeiroUso)

internal val FAIXA_PADRAO = Faixa(8 * 60, 22 * 60, DiaSemana.entries.toSet())

/** O que os passos 1 e 2 editam: o salvo, ou a pré-seleção (RN-02); sempre com ao menos uma faixa. */
fun rascunhoInicial(salva: ConfigBloqueio?, instalados: Set<AppAlvo>): ConfigBloqueio {
    val base = salva ?: ConfigBloqueio(preSelecao(instalados))
    return if (base.faixas.isEmpty()) base.copy(faixas = listOf(FAIXA_PADRAO)) else base
}

/** RN-03, RN-21 e RN-23. */
fun podeSalvar(config: ConfigBloqueio): Boolean = contarItens(config.recursos) > 0 && when (config.modo) {
    Modo.SEMPRE -> true
    Modo.HORARIOS -> config.faixas.isNotEmpty() && faixasValidas(config.faixas)
    Modo.LIMITE_DIARIO -> config.diasLimite.isNotEmpty()
}

/** RN-04: o que mostrar como bloqueado, na ordem do catálogo. */
fun itensDoResumo(recursos: Set<Recurso>): List<Recurso> = AppAlvo.entries.flatMap { app ->
    if (app.appInteiro in recursos) listOf(app.appInteiro) else app.recursos.filter { it in recursos }
}

/** DESIGN 4.7. */
fun horaTexto(minuto: Int, h24: Boolean): String {
    val hora = minuto / 60
    val resto = (minuto % 60).toString().padStart(2, '0')
    if (h24) return "${hora.toString().padStart(2, '0')}:$resto"
    val emDoze = (hora % 12).let { if (it == 0) 12 else it }
    return "$emDoze:$resto ${if (hora < 12) "AM" else "PM"}"
}

package com.luizvieira11.brainrotblocker.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.luizvieira11.brainrotblocker.deteccao.AppAlvo
import com.luizvieira11.brainrotblocker.regras.ConfigBloqueio
import com.luizvieira11.brainrotblocker.regras.CotaPausas
import com.luizvieira11.brainrotblocker.regras.MetodoSites
import com.luizvieira11.brainrotblocker.regras.cotaValida
import com.luizvieira11.brainrotblocker.regras.Operacao
import com.luizvieira11.brainrotblocker.regras.edicaoExigeSenha
import com.luizvieira11.brainrotblocker.regras.liberarSessao
import com.luizvieira11.brainrotblocker.regras.pausasExigemSenha
import com.luizvieira11.brainrotblocker.regras.pedeSenha
import com.luizvieira11.brainrotblocker.regras.sitesExigemSenha
import com.luizvieira11.brainrotblocker.regras.sitesMudaram
import com.luizvieira11.brainrotblocker.sites.EstadoSites
import com.luizvieira11.brainrotblocker.regras.temSenha
import com.luizvieira11.brainrotblocker.sites.dominioValido
import com.luizvieira11.brainrotblocker.sites.normalizarDominio
import com.luizvieira11.brainrotblocker.sites.vpnDesligadaPeloApp

/** Sobrevive à recriação da tela (tema, idioma). Não guarda nada do Android. */
class EstadoApp(primeiroUso: Boolean) : ViewModel() {
    var fluxo by mutableStateOf(fluxoInicial(primeiroUso))

    /** O bloqueio em edição nos passos 1 e 2; só vai para o disco no botão do passo 2. */
    var rascunho by mutableStateOf(ConfigBloqueio(emptySet()))
        private set
    var bloqueioSalvo by mutableStateOf(false)
    var avisoInfoFechado by mutableStateOf(false)
    var caminhoManual by mutableStateOf(false)

    /** O rascunho como começou: é contra ele que a RN-41 compara. */
    var base by mutableStateOf(ConfigBloqueio(emptySet()))
        private set
    /** RN-42: só em memória. */
    var liberadoAteTma by mutableStateOf<Long?>(null)
        private set
    var pendente by mutableStateOf<Operacao?>(null)
        private set
    var minutosPausa by mutableIntStateOf(15)

    /** A Início pausa quando vê. */
    var pausaLiberada by mutableStateOf(false)

    /** A Início mostra o aviso e oferece o administrador (RN-45). */
    var senhaCriada by mutableStateOf(false)

    fun liberar(tma: Long) {
        liberadoAteTma = liberarSessao(tma)
    }

    /** RN-42 e RN-46: histórico e senha abertos também se fecham, senão ficariam à vista sem senha. */
    fun aoSairDoApp() {
        liberadoAteTma = null
        val senhaAberta = fluxo.pagina == Pagina.SENHA && !fluxo.primeiroUso
        if (fluxo.pagina == Pagina.HISTORICO || senhaAberta) fluxo = fluxo.abrirAjustes()
        // A conferência da senha pode terminar depois daqui: sem pedido, ela não vale.
        if (fluxo.pagina == Pagina.PEDIR_SENHA) fluxo = fluxo.voltar() ?: fluxo
        // Em "Esqueci a senha" o pedido fica: a tela continua e volta para a senha.
        if (fluxo.pagina != Pagina.ESQUECI) {
            pendente = null
            pausasPendentes = null
            sitesPendentes = null
            siteRemoverPendente = null
        }
    }

    private var removendoAdmin = false

    /** RN-45: a remoção é assíncrona no Android; até ele confirmar, já conta como desligado. */
    fun desligarAdmin(sistema: Sistema) {
        sistema.desativarAdmin()
        removendoAdmin = true
    }

    fun adminLigado(sistema: Sistema): Boolean {
        val ativo = sistema.adminAtivo()
        if (!ativo) removendoAdmin = false
        return ativo && !removendoAdmin
    }

    /** RN-41: executa já, ou abre a senha e guarda o pedido (sem guardar lambda). */
    fun pedir(op: Operacao, sistema: Sistema, executar: () -> Unit) {
        val tma = sistema.tempoAtual().tma
        if (!pedeSenha(op, temSenha(sistema.lerSenha(), tma), liberadoAteTma, tma)) return executar()
        pendente = op
        fluxo = fluxo.abrirPedido()
    }

    /** Senha certa: libera a sessão, volta à origem e faz o pedido. */
    fun concluirPedido(sistema: Sistema, tma: Long) {
        val op = pendente ?: return
        liberar(tma)
        pendente = null
        fluxo = fluxo.voltar() ?: return
        when (op) {
            Operacao.SALVAR_BLOQUEIO -> gravar(sistema)
            Operacao.PAUSAR -> pausaLiberada = true
            Operacao.DESLIGAR_ADMIN -> desligarAdmin(sistema)
            Operacao.SENHA -> fluxo = fluxo.abrirSenha()
            Operacao.HISTORICO -> fluxo = fluxo.abrirHistorico()
            Operacao.RETOMAR, Operacao.CANCELAR_ESPERA, Operacao.DESBLOQUEAR_QUEBRADO, Operacao.LIGAR_ADMIN -> Unit
            Operacao.PAUSAS -> pausasPendentes?.let { gravarPausas(sistema, it) }
            Operacao.SITES -> sitesPendentes?.let { gravarSites(sistema, it.first, it.second) }
            Operacao.DESLIGAR_VPN -> executarDesligarVpn(sistema)
            Operacao.REMOVER_SITE -> siteRemoverPendente?.let { executarRemoverSite(sistema, it) }
            Operacao.RELIGAR_VPN -> Unit
        }
    }

    var pausasPendentes by mutableStateOf<CotaPausas?>(null)
        private set

    /** RN-27 e RN-41: diminuir grava já; aumentar passa antes pela senha. */
    fun salvarPausas(sistema: Sistema, cota: CotaPausas) {
        val antes = sistema.lerConfig()?.pausas ?: return
        if (!cotaValida(cota)) return
        if (!pausasExigemSenha(antes, cota)) return gravarPausas(sistema, cota)
        pausasPendentes = cota
        pedir(Operacao.PAUSAS, sistema) { gravarPausas(sistema, cota) }
    }

    private fun gravarPausas(sistema: Sistema, cota: CotaPausas) {
        val config = sistema.lerConfig() ?: return
        sistema.salvarConfig(config.copy(pausas = cota))
        pausasPendentes = null
    }

    var sitesPendentes by mutableStateOf<Pair<MetodoSites, String>?>(null)
        private set

    var dnsEmConfiguracao by mutableStateOf<String?>(null)
        private set

    /** RN-41 e RN-52: DNS_PRIVADO só grava ao confirmar "Verificar" (VERIFICADO). */
    fun salvarSites(sistema: Sistema, metodo: MetodoSites, provedorId: String) {
        val antes = sistema.lerConfig() ?: return
        if (!sitesExigemSenha(antes, antes.copy(metodoSites = metodo, provedorId = provedorId))) {
            return gravarSites(sistema, metodo, provedorId)
        }
        sitesPendentes = metodo to provedorId
        pedir(Operacao.SITES, sistema) { gravarSites(sistema, metodo, provedorId) }
    }

    private fun gravarSites(sistema: Sistema, metodo: MetodoSites, provedorId: String) {
        if (metodo == MetodoSites.DNS_PRIVADO) {
            dnsEmConfiguracao = provedorId
            sitesPendentes = null
            fluxo = fluxo.abrirDns()
            return
        }
        dnsEmConfiguracao = null
        val antes = sistema.lerConfig() ?: return
        val nova = antes.copy(metodoSites = metodo, provedorId = provedorId)
        if (sitesMudaram(antes, nova)) {
            if (antes.metodoSites == MetodoSites.VPN_LOCAL && metodo != MetodoSites.VPN_LOCAL) {
                sistema.desligarVpn()
            }
            // RN-58: "já funcionou" conta desde a última troca. Zera antes: o serviço reage à config.
            sistema.salvarSites(EstadoSites())
            sistema.salvarConfig(nova)
        }
        sitesPendentes = null
        fluxo = when (metodo) {
            MetodoSites.VPN_LOCAL -> fluxo.abrirVpn()
            MetodoSites.NENHUM -> fluxo.avancar()
            MetodoSites.DNS_PRIVADO -> fluxo.abrirDns()
        }
    }

    /** RN-52: só persiste DNS_PRIVADO depois que o usuário confirma VERIFICADO. */
    fun confirmarDnsVerificado(sistema: Sistema) {
        val antes = sistema.lerConfig() ?: return
        val provedorId = dnsEmConfiguracao ?: antes.provedorId
        val nova = antes.copy(metodoSites = MetodoSites.DNS_PRIVADO, provedorId = provedorId)
        if (sitesMudaram(antes, nova)) {
            if (antes.metodoSites == MetodoSites.VPN_LOCAL) {
                sistema.desligarVpn()
            }
            sistema.salvarConfig(nova)
        }
        sistema.salvarSites(EstadoSites(jaFuncionou = true))
        dnsEmConfiguracao = null
    }

    fun cancelarDnsEmConfiguracao() {
        dnsEmConfiguracao = null
    }

    var siteRemoverPendente by mutableStateOf<String?>(null)
        private set

    fun desligarVpnPeloApp(sistema: Sistema) {
        pedir(Operacao.DESLIGAR_VPN, sistema) { executarDesligarVpn(sistema) }
    }

    private fun executarDesligarVpn(sistema: Sistema) {
        sistema.salvarSites(vpnDesligadaPeloApp(sistema.lerSites()))
        sistema.desligarVpn()
    }

    fun religarVpn(sistema: Sistema, aoResultado: (Boolean) -> Unit) {
        sistema.ligarVpn(aoResultado)
    }

    fun adicionarSitePessoal(sistema: Sistema, entrada: String): Boolean {
        val dominio = normalizarDominio(entrada)
        if (!dominioValido(dominio)) return false
        val config = sistema.lerConfig() ?: return false
        if (dominio !in config.listaPessoal) {
            sistema.salvarConfig(config.copy(listaPessoal = config.listaPessoal + dominio))
        }
        return true
    }

    fun removerSitePessoal(sistema: Sistema, dominio: String) {
        siteRemoverPendente = dominio
        pedir(Operacao.REMOVER_SITE, sistema) { executarRemoverSite(sistema, dominio) }
    }

    private fun executarRemoverSite(sistema: Sistema, dominio: String) {
        val config = sistema.lerConfig() ?: return
        sistema.salvarConfig(config.copy(listaPessoal = config.listaPessoal - dominio))
        siteRemoverPendente = null
    }

    fun mudar(novo: ConfigBloqueio) {
        rascunho = novo
    }

    /** Entra no passo 1, partindo do salvo ou da pré-seleção. */
    fun comecarEdicao(sistema: Sistema) {
        val instalados = AppAlvo.entries.filter { sistema.versaoInstalada(it) != null }.toSet()
        rascunho = rascunhoInicial(sistema.lerConfig(), instalados)
        base = rascunho
        fluxo = if (fluxo.primeiroUso) fluxo.avancar() else fluxo.editar()
    }

    /** RN-41: afrouxar pede senha antes de gravar. */
    fun salvar(sistema: Sistema) {
        if (edicaoExigeSenha(base, rascunho)) {
            pedir(Operacao.SALVAR_BLOQUEIO, sistema) { gravar(sistema) }
        } else {
            gravar(sistema)
        }
    }

    private fun gravar(sistema: Sistema) {
        // Sites e pausas têm telas próprias: o rascunho pode ser mais velho que o salvo.
        val salva = sistema.lerConfig() ?: rascunho
        sistema.salvarConfig(
            rascunho.copy(
                metodoSites = salva.metodoSites,
                provedorId = salva.provedorId,
                pausas = salva.pausas,
                listaPessoal = salva.listaPessoal,
            ),
        )
        bloqueioSalvo = !fluxo.primeiroUso
        fluxo = fluxo.avancar()
    }
}

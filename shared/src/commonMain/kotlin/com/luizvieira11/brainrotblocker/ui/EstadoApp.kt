package com.luizvieira11.brainrotblocker.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.luizvieira11.brainrotblocker.deteccao.AppAlvo
import com.luizvieira11.brainrotblocker.regras.ConfigBloqueio
import com.luizvieira11.brainrotblocker.regras.Operacao
import com.luizvieira11.brainrotblocker.regras.edicaoExigeSenha
import com.luizvieira11.brainrotblocker.regras.liberarSessao
import com.luizvieira11.brainrotblocker.regras.pedeSenha
import com.luizvieira11.brainrotblocker.regras.temSenha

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

    /** RN-42 e RN-46: o histórico aberto também se fecha, senão ficaria à vista sem senha. */
    fun aoSairDoApp() {
        liberadoAteTma = null
        if (fluxo.pagina == Pagina.HISTORICO) fluxo = fluxo.abrirAjustes()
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
        liberar(tma)
        val op = pendente ?: return
        pendente = null
        fluxo = fluxo.voltar() ?: return
        when (op) {
            Operacao.SALVAR_BLOQUEIO -> gravar(sistema)
            Operacao.PAUSAR -> pausaLiberada = true
            Operacao.DESLIGAR_ADMIN -> desligarAdmin(sistema)
            Operacao.SENHA -> fluxo = fluxo.abrirSenha()
            Operacao.HISTORICO -> fluxo = fluxo.abrirHistorico()
            Operacao.RETOMAR, Operacao.CANCELAR_ESPERA, Operacao.DESBLOQUEAR_QUEBRADO, Operacao.LIGAR_ADMIN -> Unit
        }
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
        sistema.salvarConfig(rascunho)
        bloqueioSalvo = !fluxo.primeiroUso
        fluxo = fluxo.avancar()
    }
}

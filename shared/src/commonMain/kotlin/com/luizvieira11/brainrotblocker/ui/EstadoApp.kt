package com.luizvieira11.brainrotblocker.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.luizvieira11.brainrotblocker.deteccao.AppAlvo
import com.luizvieira11.brainrotblocker.regras.ConfigBloqueio

/** Sobrevive à recriação da tela (tema, idioma). Não guarda nada do Android. */
class EstadoApp(primeiroUso: Boolean) : ViewModel() {
    var fluxo by mutableStateOf(fluxoInicial(primeiroUso))

    /** O bloqueio em edição nos passos 1 e 2; só vai para o disco no botão do passo 2. */
    var rascunho by mutableStateOf(ConfigBloqueio(emptySet()))
        private set
    var bloqueioSalvo by mutableStateOf(false)
    var avisoInfoFechado by mutableStateOf(false)
    var caminhoManual by mutableStateOf(false)

    fun mudar(novo: ConfigBloqueio) {
        rascunho = novo
    }

    /** Entra no passo 1, partindo do salvo ou da pré-seleção. */
    fun comecarEdicao(sistema: Sistema) {
        val instalados = AppAlvo.entries.filter { sistema.versaoInstalada(it) != null }.toSet()
        rascunho = rascunhoInicial(sistema.lerConfig(), instalados)
        fluxo = if (fluxo.primeiroUso) fluxo.avancar() else fluxo.editar()
    }

    fun salvar(sistema: Sistema) {
        sistema.salvarConfig(rascunho)
        bloqueioSalvo = !fluxo.primeiroUso
        fluxo = fluxo.avancar()
    }
}

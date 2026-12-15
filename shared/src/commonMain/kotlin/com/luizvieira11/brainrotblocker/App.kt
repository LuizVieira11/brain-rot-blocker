package com.luizvieira11.brainrotblocker

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import com.luizvieira11.brainrotblocker.ui.Ajustes
import com.luizvieira11.brainrotblocker.ui.BoasVindas
import com.luizvieira11.brainrotblocker.ui.Divulgacao
import com.luizvieira11.brainrotblocker.ui.DivulgacaoVpn
import com.luizvieira11.brainrotblocker.ui.Esqueci
import com.luizvieira11.brainrotblocker.ui.GuiaDns
import com.luizvieira11.brainrotblocker.ui.EstadoApp
import com.luizvieira11.brainrotblocker.ui.Historico
import com.luizvieira11.brainrotblocker.ui.Inicio
import com.luizvieira11.brainrotblocker.ui.ListaPermissoes
import com.luizvieira11.brainrotblocker.ui.LocalCores
import com.luizvieira11.brainrotblocker.ui.OQueBloquear
import com.luizvieira11.brainrotblocker.ui.Pagina
import com.luizvieira11.brainrotblocker.ui.PedirSenha
import com.luizvieira11.brainrotblocker.ui.Pronto
import com.luizvieira11.brainrotblocker.ui.QuandoBloquear
import com.luizvieira11.brainrotblocker.ui.SenhaTela
import com.luizvieira11.brainrotblocker.ui.Sistema
import com.luizvieira11.brainrotblocker.ui.Sites
import com.luizvieira11.brainrotblocker.ui.TelaVpn
import com.luizvieira11.brainrotblocker.ui.TemaDoApp

/** [botaoVoltar] liga o voltar do sistema: recebe se deve interceptar e o que fazer. */
@Composable
fun App(sistema: Sistema, botaoVoltar: @Composable (Boolean, () -> Unit) -> Unit) {
    val estado = viewModel { EstadoApp(primeiroUso = sistema.lerConfig() == null) }
    var tema by remember { mutableStateOf(sistema.lerTema()) }
    TemaDoApp(tema) {
        val noite = LocalCores.current.escuro
        val pagina = estado.fluxo.pagina
        // O1 tem gradiente atrás da barra de status.
        LaunchedEffect(noite, pagina) { sistema.ajustarBarras(noite || pagina == Pagina.BOAS_VINDAS, noite) }
        val voltar: () -> Unit = { estado.fluxo.voltar()?.let { estado.fluxo = it } }
        botaoVoltar(estado.fluxo.voltar() != null, voltar)
        // RN-42: sair do app encerra a sessão liberada.
        LifecycleEventEffect(Lifecycle.Event.ON_STOP) { estado.aoSairDoApp() }
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            when (pagina) {
                Pagina.BOAS_VINDAS -> BoasVindas { estado.fluxo = estado.fluxo.avancar() }
                Pagina.PERMISSOES -> ListaPermissoes(sistema, estado, voltar)
                Pagina.DIVULGACAO -> Divulgacao(sistema, estado, voltar)
                Pagina.PRONTO -> Pronto(sistema, estado, voltar)
                Pagina.O_QUE -> OQueBloquear(sistema, estado, voltar)
                Pagina.QUANDO -> QuandoBloquear(sistema, estado, voltar)
                Pagina.INICIO -> Inicio(sistema, estado)
                Pagina.AJUSTES -> Ajustes(sistema, estado, tema, voltar) {
                    sistema.salvarTema(it)
                    tema = it
                }
                Pagina.SENHA -> SenhaTela(sistema, estado, voltar)
                Pagina.PEDIR_SENHA -> PedirSenha(sistema, estado, voltar)
                Pagina.ESQUECI -> Esqueci(sistema, estado, voltar)
                Pagina.HISTORICO -> Historico(sistema, voltar)
                Pagina.SITES -> Sites(sistema, estado, voltar)
                Pagina.DNS -> GuiaDns(sistema, estado, voltar)
                Pagina.DIVULGACAO_VPN -> DivulgacaoVpn(sistema, estado, voltar)
                Pagina.VPN -> TelaVpn(sistema, estado, voltar)
            }
        }
    }
}

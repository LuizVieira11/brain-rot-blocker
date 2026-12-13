package com.luizvieira11.brainrotblocker.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import brainrotblocker.shared.generated.resources.*
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** Relido a cada volta ao app: é quando a pessoa chega das configurações do sistema. */
@Composable
fun permissoesAtuais(sistema: Sistema): Permissoes {
    var permissoes by remember { mutableStateOf(sistema.permissoes()) }
    LifecycleResumeEffect(sistema) {
        permissoes = sistema.permissoes()
        onPauseOrDispose {}
    }
    return permissoes
}

/** O1. */
@Composable
fun BoasVindas(aoComecar: () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val faixa = maxHeight * 0.4f
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).navigationBarsPadding()) {
            Column(
                Modifier.fillMaxWidth().heightIn(min = faixa).gradientePrincipal(RectangleShape)
                    .statusBarsPadding().padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.Bottom),
            ) {
                Icon(painterResource(Res.drawable.ic_shield), null, Modifier.size(48.dp), Color.White)
                Text(
                    stringResource(Res.string.marca),
                    Modifier.semantics { heading() },
                    Color.White,
                    style = MaterialTheme.typography.headlineMedium,
                )
                Text(stringResource(Res.string.o1_frase), color = Color.White, style = MaterialTheme.typography.bodyLarge)
            }
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Destaque(Res.drawable.ic_lock, Res.string.o1_escolha)
                Destaque(Res.drawable.ic_schedule, Res.string.o1_quando)
                Destaque(Res.drawable.ic_shield_lock, Res.string.o1_senha)
                Destaque(Res.drawable.ic_language, Res.string.o1_sites)
                BotaoGradiente(
                    stringResource(Res.string.comecar),
                    aoComecar,
                    Modifier.fillMaxWidth(),
                    icone = Res.drawable.ic_arrow_forward,
                )
            }
        }
    }
}

@Composable
private fun Destaque(icone: DrawableResource, texto: StringResource) {
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Icon(painterResource(icone), null, tint = MaterialTheme.colorScheme.primary)
        Text(stringResource(texto), style = MaterialTheme.typography.bodyLarge)
    }
}

/** Uma permissão: estado em ícone e palavra. [aoTocar] nulo: só informa. [alerta]: o porquê, em warning. */
@Composable
fun LinhaPermissao(
    icone: DrawableResource,
    titulo: String,
    ativa: Boolean,
    valor: String,
    aoTocar: (() -> Unit)? = null,
    apoio: String? = null,
    alerta: Boolean = false,
) {
    val cores = LocalCores.current
    Row(
        Modifier.fillMaxWidth()
            .then(if (aoTocar != null) Modifier.clickable(role = Role.Button, onClick = aoTocar) else Modifier)
            .heightIn(min = 72.dp).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Icon(
            painterResource(if (ativa) Res.drawable.ic_check_circle else icone),
            null,
            tint = when {
                ativa -> cores.success
                alerta -> cores.warning
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
        Column(Modifier.weight(1f)) {
            Text(titulo, style = MaterialTheme.typography.bodyLarge)
            if (apoio != null) {
                Text(
                    apoio,
                    color = if (alerta) cores.warning else MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                valor,
                color = if (alerta) cores.warning else MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.labelLarge,
            )
            if (aoTocar != null) Icon(painterResource(Res.drawable.ic_chevron_right), null)
        }
    }
}

@Composable
private fun Permissoes(sistema: Sistema, permissoes: Permissoes, estado: EstadoApp, tocavel: Boolean) {
    val recusada = !permissoes.acessibilidade && estado.fluxo.recusou
    val ativar = stringResource(Res.string.ativar)
    val ativa = stringResource(Res.string.ativa)
    Grupo {
        LinhaPermissao(
            Res.drawable.ic_accessibility_new,
            stringResource(Res.string.perm_acessibilidade),
            permissoes.acessibilidade,
            when {
                permissoes.acessibilidade -> ativa
                recusada -> stringResource(Res.string.tentar_de_novo)
                else -> ativar
            },
            aoTocar = if (tocavel && !permissoes.acessibilidade) {
                { estado.fluxo = estado.fluxo.abrirDivulgacao() }
            } else {
                null
            },
            apoio = stringResource(if (recusada) Res.string.sem_isso else Res.string.perm_acessibilidade_apoio),
            alerta = recusada,
        )
        Divisor()
        LinhaPermissao(
            Res.drawable.ic_battery_saver,
            stringResource(Res.string.perm_bateria),
            permissoes.bateriaLiberada,
            if (permissoes.bateriaLiberada) ativa else ativar,
            aoTocar = if (tocavel && !permissoes.bateriaLiberada) sistema::abrirBateria else null,
            apoio = stringResource(Res.string.recomendada),
        )
        if (sistema.android13) {
            Divisor()
            LinhaPermissao(
                Res.drawable.ic_notifications_off,
                stringResource(Res.string.perm_notificacoes),
                permissoes.notificacoes,
                if (permissoes.notificacoes) ativa else ativar,
                aoTocar = if (tocavel && !permissoes.notificacoes) sistema::pedirNotificacoes else null,
                apoio = stringResource(Res.string.recomendada),
            )
        }
    }
}

/** O2. */
@Composable
fun ListaPermissoes(sistema: Sistema, estado: EstadoApp, aoVoltar: () -> Unit) {
    val permissoes = permissoesAtuais(sistema)
    Estrutura(stringResource(Res.string.permissoes), aoVoltar) {
        Text(stringResource(Res.string.o2_precisa), style = MaterialTheme.typography.bodyLarge)
        Permissoes(sistema, permissoes, estado, tocavel = true)
        if (estado.caminhoManual && !permissoes.acessibilidade) {
            Text(stringResource(Res.string.caminho_manual), style = MaterialTheme.typography.bodyMedium)
        }
        BotaoGradiente(
            stringResource(Res.string.continuar),
            { estado.fluxo = estado.fluxo.avancar() },
            Modifier.fillMaxWidth(),
        )
    }
}

/** O3: divulgação em destaque, com o texto da spec 3.1. */
@Composable
fun Divulgacao(sistema: Sistema, estado: EstadoApp, aoVoltar: () -> Unit) {
    val rolagem = rememberScrollState()
    var leu by remember { mutableStateOf(false) }
    // maxValue só vale depois de medir a tela.
    LaunchedEffect(rolagem.value, rolagem.maxValue) {
        if (rolagem.maxValue != Int.MAX_VALUE && rolagem.value >= rolagem.maxValue) leu = true
    }
    Scaffold(
        topBar = { BarraSuperior(stringResource(Res.string.o3_barra), aoVoltar) },
        bottomBar = {
            val recusar: @Composable (Modifier) -> Unit = { modifier ->
                OutlinedButton(
                    onClick = { estado.fluxo = estado.fluxo.recusar() },
                    modifier = modifier.heightIn(min = 56.dp),
                ) { Text(stringResource(Res.string.recusar), textAlign = TextAlign.Center) }
            }
            val aceitar: @Composable (Modifier) -> Unit = { modifier ->
                BotaoGradiente(
                    stringResource(Res.string.aceitar_abrir),
                    {
                        estado.fluxo = estado.fluxo.aceitar()
                        estado.caminhoManual = !sistema.abrirAcessibilidade()
                    },
                    modifier,
                    habilitado = leu,
                )
            }
            Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                val margem = Modifier.windowInsetsPadding(WindowInsets.navigationBars).padding(12.dp)
                // DESIGN 6: com fonte grande, lado a lado partiria as palavras.
                if (LocalDensity.current.fontScale > 1.3f) {
                    Column(margem, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        aceitar(Modifier.fillMaxWidth())
                        recusar(Modifier.fillMaxWidth())
                    }
                } else {
                    Row(margem.height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        recusar(Modifier.weight(1f).fillMaxHeight())
                        aceitar(Modifier.weight(1f).fillMaxHeight())
                    }
                }
            }
        },
    ) { margens ->
        Column(
            Modifier.fillMaxSize().padding(margens).verticalScroll(rolagem).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Icon(
                painterResource(Res.drawable.ic_accessibility_new),
                null,
                Modifier.size(48.dp),
                MaterialTheme.colorScheme.primary,
            )
            Text(
                stringResource(Res.string.divulgacao_titulo),
                Modifier.semantics { heading() },
                style = MaterialTheme.typography.headlineSmall,
            )
            listOf(
                Res.string.divulgacao_le_titulo to Res.string.divulgacao_le,
                Res.string.divulgacao_para_titulo to Res.string.divulgacao_para,
                Res.string.divulgacao_faz_titulo to Res.string.divulgacao_faz,
                Res.string.divulgacao_vai_titulo to Res.string.divulgacao_vai,
            ).forEach { (titulo, texto) ->
                Column {
                    Text(
                        stringResource(titulo),
                        Modifier.semantics { heading() },
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Text(stringResource(texto), style = MaterialTheme.typography.bodyLarge)
                }
            }
            Text(stringResource(Res.string.divulgacao_desligar), style = MaterialTheme.typography.bodyLarge)
        }
    }
}

/** O4. */
@Composable
fun Pronto(sistema: Sistema, estado: EstadoApp, aoVoltar: () -> Unit) {
    val permissoes = permissoesAtuais(sistema)
    Estrutura(stringResource(Res.string.permissoes), aoVoltar) {
        Text(
            stringResource(Res.string.o4_titulo),
            Modifier.semantics { heading() },
            style = MaterialTheme.typography.headlineMedium,
        )
        Permissoes(sistema, permissoes, estado, tocavel = false)
        BotaoGradiente(
            stringResource(Res.string.criar_meu_bloqueio),
            { estado.comecarEdicao(sistema) },
            Modifier.fillMaxWidth(),
        )
    }
}

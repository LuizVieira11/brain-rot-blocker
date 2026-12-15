package com.luizvieira11.brainrotblocker.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.RadioButton
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Scaffold
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import brainrotblocker.shared.generated.resources.Res
import brainrotblocker.shared.generated.resources.bloquear_tudo
import brainrotblocker.shared.generated.resources.busca_para_de_funcionar
import brainrotblocker.shared.generated.resources.estado_bloqueado
import brainrotblocker.shared.generated.resources.estado_liberado
import brainrotblocker.shared.generated.resources.ic_arrow_back
import brainrotblocker.shared.generated.resources.ic_check
import brainrotblocker.shared.generated.resources.ic_shield_fill
import brainrotblocker.shared.generated.resources.ic_warning
import brainrotblocker.shared.generated.resources.modo_explorar
import brainrotblocker.shared.generated.resources.nao_instalado
import brainrotblocker.shared.generated.resources.passo_de
import brainrotblocker.shared.generated.resources.precisa_acessibilidade
import brainrotblocker.shared.generated.resources.so_busca
import brainrotblocker.shared.generated.resources.voltar
import com.luizvieira11.brainrotblocker.regras.ModoExplorar
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** DESIGN 4.11. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BarraSuperior(
    titulo: String,
    aoVoltar: () -> Unit,
    rolagem: TopAppBarScrollBehavior? = null,
    iconeVoltar: DrawableResource = Res.drawable.ic_arrow_back,
    descricaoVoltar: StringResource = Res.string.voltar,
) {
    TopAppBar(
        title = { Text(titulo, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge) },
        navigationIcon = {
            IconButton(onClick = aoVoltar) {
                Icon(painterResource(iconeVoltar), stringResource(descricaoVoltar))
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer),
        scrollBehavior = rolagem,
    )
}

/** DESIGN 4.6. */
@Composable
fun BarraPassos(passo: Int, total: Int = 2) {
    val descricao = stringResource(Res.string.passo_de, passo, total)
    Row(
        Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = descricao },
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        repeat(total) { indice ->
            val cor = if (indice < passo) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.surfaceContainerHighest
            }
            Box(Modifier.weight(1f).height(4.dp).clip(CircleShape).background(cor))
        }
    }
}

/** Botão principal (DESIGN 2.2 e 4.5). Carregando mantém o gradiente e a largura, sem aceitar toque. */
@Composable
fun BotaoGradiente(
    rotulo: String,
    aoTocar: () -> Unit,
    modifier: Modifier = Modifier,
    habilitado: Boolean = true,
    carregando: Boolean = false,
    icone: DrawableResource? = null,
) {
    Button(
        onClick = { if (!carregando) aoTocar() },
        modifier = modifier.heightIn(min = 56.dp)
            .then(if (habilitado) Modifier.gradientePrincipal(CircleShape) else Modifier),
        enabled = habilitado,
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            contentColor = Color.White,
            disabledContainerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
            disabledContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
        ),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Row(
                Modifier.alpha(if (carregando) 0f else 1f),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(rotulo, textAlign = TextAlign.Center)
                if (icone != null) {
                    Spacer(Modifier.width(8.dp))
                    Icon(painterResource(icone), null, Modifier.size(20.dp))
                }
            }
            if (carregando) CircularProgressIndicator(Modifier.size(20.dp), Color.White, strokeWidth = 2.dp)
        }
    }
}

/** DESIGN 4.5. Vai no `bottomBar`; com fonte grande, o botão desce para a linha de baixo. */
@Composable
fun RodapeAcao(
    resumo: String,
    rotulo: String,
    aoTocar: () -> Unit,
    habilitado: Boolean = true,
    icone: DrawableResource? = null,
) {
    Surface(
        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars).padding(12.dp).fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        FlowRow(
            Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                resumo,
                Modifier.weight(1f).widthIn(min = 120.dp).align(Alignment.CenterVertically)
                    .semantics { liveRegion = LiveRegionMode.Polite },
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyLarge,
            )
            BotaoGradiente(rotulo, aoTocar, habilitado = habilitado, icone = icone)
        }
    }
}

internal const val ESCALA_FONTE_EMPILHAR = 1.3f

@Composable
internal fun cadaSegundo(intervaloMs: Long = 1_000L): Int {
    var tique by remember { mutableIntStateOf(0) }
    val dono = LocalLifecycleOwner.current
    LaunchedEffect(dono, intervaloMs) {
        dono.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                tique++
                delay(intervaloMs)
            }
        }
    }
    return tique
}

/** O3 / 5.6: divulgação em destaque com rolagem obrigatória até o fim. */
@Composable
internal fun TelaDivulgacao(
    tituloBarra: String,
    icone: DrawableResource,
    descricaoIcone: String?,
    rotuloAceitar: String,
    rotuloRecusar: String,
    aoVoltar: () -> Unit,
    aoRecusar: () -> Unit,
    aoAceitar: () -> Unit,
    conteudo: @Composable ColumnScope.() -> Unit,
) {
    val rolagem = rememberScrollState()
    var leu by remember { mutableStateOf(false) }
    LaunchedEffect(rolagem.value, rolagem.maxValue) {
        if (rolagem.maxValue != Int.MAX_VALUE && rolagem.value >= rolagem.maxValue) leu = true
    }
    Scaffold(
        topBar = { BarraSuperior(tituloBarra, aoVoltar) },
        bottomBar = {
            val recusar: @Composable (Modifier) -> Unit = { modifier ->
                OutlinedButton(
                    onClick = aoRecusar,
                    modifier = modifier.heightIn(min = 56.dp),
                ) { Text(rotuloRecusar, textAlign = TextAlign.Center) }
            }
            val aceitar: @Composable (Modifier) -> Unit = { modifier ->
                BotaoGradiente(rotuloAceitar, aoAceitar, modifier, habilitado = leu)
            }
            Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                val margem = Modifier.windowInsetsPadding(WindowInsets.navigationBars).padding(12.dp)
                if (LocalDensity.current.fontScale > ESCALA_FONTE_EMPILHAR) {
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
                painterResource(icone),
                descricaoIcone,
                Modifier.size(48.dp),
                MaterialTheme.colorScheme.primary,
            )
            conteudo()
        }
    }
}

/** DESIGN 4.3: nome, cartão com as chaves ([chaves]) e o que continua liberado. */
@Composable
fun CartaoApp(
    nome: String,
    icone: DrawableResource,
    instalado: Boolean,
    semAcessibilidade: Boolean,
    rodape: String,
    chaves: @Composable ColumnScope.() -> Unit,
) {
    val corDoNome = if (instalado) {
        MaterialTheme.colorScheme.onSurface
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(
                Modifier.size(40.dp).clip(MaterialTheme.shapes.small)
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                contentAlignment = Alignment.Center,
            ) {
                Icon(painterResource(icone), null, tint = corDoNome)
            }
            Column {
                Text(nome, Modifier.semantics { heading() }, corDoNome, style = MaterialTheme.typography.titleMedium)
                if (!instalado) {
                    Text(
                        stringResource(Res.string.nao_instalado),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }
        }
        Grupo {
            if (semAcessibilidade) {
                Row(
                    Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(painterResource(Res.drawable.ic_warning), null, Modifier.size(20.dp), LocalCores.current.warning)
                    Text(
                        stringResource(Res.string.precisa_acessibilidade),
                        color = LocalCores.current.warning,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            chaves()
        }
        // Com o app inteiro bloqueado não há o que continue liberado.
        if (rodape.isNotEmpty()) Text(
            rodape,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

/** DESIGN 4.3: a linha inteira é um nó só, "Shorts, bloqueado, chave". */
@Composable
fun LinhaChave(
    rotulo: String,
    ligada: Boolean,
    aoMudar: () -> Unit,
    habilitada: Boolean = true,
    apoio: String? = null,
) {
    val estado = stringResource(if (ligada) Res.string.estado_bloqueado else Res.string.estado_liberado)
    Row(
        Modifier.fillMaxWidth()
            .toggleable(value = ligada, enabled = habilitada, role = Role.Switch) { aoMudar() }
            .semantics { stateDescription = estado }
            .heightIn(min = 56.dp)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(Modifier.weight(1f).alpha(if (habilitada) 1f else 0.38f)) {
            Text(rotulo, style = MaterialTheme.typography.bodyLarge)
            if (apoio != null) {
                Text(
                    apoio,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
        Switch(
            checked = ligada,
            onCheckedChange = null,
            enabled = habilitada,
            colors = SwitchDefaults.colors(checkedIconColor = MaterialTheme.colorScheme.primary),
            thumbContent = if (ligada) {
                { Icon(painterResource(Res.drawable.ic_shield_fill), null, Modifier.size(16.dp)) }
            } else {
                null
            },
        )
    }
}

/** DESIGN 4.4. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SeletorExplorar(modo: ModoExplorar, aoEscolher: (ModoExplorar) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(
                stringResource(Res.string.modo_explorar),
                Modifier.align(Alignment.CenterVertically),
                MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
            SingleChoiceSegmentedButtonRow(Modifier.weight(1f).widthIn(min = 240.dp)) {
                ModoExplorar.entries.forEachIndexed { indice, opcao ->
                    val escolhida = opcao == modo
                    SegmentedButton(
                        selected = escolhida,
                        onClick = { aoEscolher(opcao) },
                        shape = SegmentedButtonDefaults.itemShape(indice, ModoExplorar.entries.size),
                        icon = {
                            SegmentedButtonDefaults.Icon(escolhida, activeContent = {
                                Icon(painterResource(Res.drawable.ic_check), null, Modifier.size(18.dp))
                            })
                        },
                    ) {
                        Text(
                            stringResource(
                                when (opcao) {
                                    ModoExplorar.SO_BUSCA -> Res.string.so_busca
                                    ModoExplorar.TUDO -> Res.string.bloquear_tudo
                                },
                            ),
                        )
                    }
                }
            }
        }
        if (modo == ModoExplorar.TUDO) {
            Text(
                stringResource(Res.string.busca_para_de_funcionar),
                Modifier.padding(top = 4.dp),
                MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

/** Cartão de escolha única (DESIGN 5.4 e 5.6). */
@Composable
fun CartaoOpcao(
    escolhido: Boolean,
    icone: DrawableResource,
    titulo: String,
    aoEscolher: () -> Unit,
    selo: String? = null,
    apoio: @Composable ColumnScope.() -> Unit = {},
) {
    Surface(
        Modifier.fillMaxWidth().selectable(escolhido, role = Role.RadioButton, onClick = aoEscolher),
        shape = MaterialTheme.shapes.medium,
        color = if (escolhido) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = if (escolhido) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
    ) {
        Row(
            Modifier.heightIn(min = 72.dp).padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            RadioButton(escolhido, onClick = null)
            Icon(painterResource(icone), null)
            Column(Modifier.weight(1f)) {
                Text(titulo, style = MaterialTheme.typography.titleMedium)
                if (selo != null) {
                    Text(selo, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
                }
                apoio()
            }
        }
    }
}

/** DESIGN 4.10. Sem botão de dispensar: some quando o problema some. */
@Composable
fun Aviso(icone: DrawableResource, titulo: String, acao: String, aoTocar: () -> Unit, texto: String? = null) {
    val cores = LocalCores.current
    Surface(
        Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
        shape = MaterialTheme.shapes.medium,
        color = cores.warningContainer,
        contentColor = cores.onWarningContainer,
    ) {
        Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(painterResource(icone), null)
            Column(Modifier.weight(1f)) {
                Text(titulo, style = MaterialTheme.typography.titleSmall)
                if (texto != null) Text(texto, style = MaterialTheme.typography.bodyMedium)
                TextButton(
                    onClick = aoTocar,
                    modifier = Modifier.align(Alignment.End),
                    colors = ButtonDefaults.textButtonColors(contentColor = cores.onWarningContainer),
                ) { Text(acao) }
            }
        }
    }
}

/** Tela com barra superior, conteúdo rolável e, se houver, rodapé fixo. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Estrutura(
    titulo: String,
    aoVoltar: () -> Unit,
    rodape: @Composable () -> Unit = {},
    iconeVoltar: DrawableResource = Res.drawable.ic_arrow_back,
    descricaoVoltar: StringResource = Res.string.voltar,
    conteudo: @Composable ColumnScope.() -> Unit,
) {
    val rolagem = TopAppBarDefaults.pinnedScrollBehavior()
    Scaffold(
        Modifier.nestedScroll(rolagem.nestedScrollConnection),
        topBar = { BarraSuperior(titulo, aoVoltar, rolagem, iconeVoltar, descricaoVoltar) },
        bottomBar = rodape,
    ) { margens ->
        Column(
            Modifier.fillMaxSize().padding(margens).verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            content = conteudo,
        )
    }
}

/** DESIGN 2.1 e 3.5: cartão de grupo. */
@Composable
fun Grupo(conteudo: @Composable ColumnScope.() -> Unit) {
    Surface(
        Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = if (LocalCores.current.escuro) {
            MaterialTheme.colorScheme.surfaceContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
    ) {
        Column(content = conteudo)
    }
}

@Composable
fun Divisor() = HorizontalDivider(Modifier.padding(start = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)

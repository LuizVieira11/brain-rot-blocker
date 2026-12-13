package com.luizvieira11.brainrotblocker.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import brainrotblocker.shared.generated.resources.*
import com.luizvieira11.brainrotblocker.regras.ConfigBloqueio
import com.luizvieira11.brainrotblocker.regras.DiaSemana
import com.luizvieira11.brainrotblocker.regras.Faixa
import com.luizvieira11.brainrotblocker.regras.MINUTO_MS
import com.luizvieira11.brainrotblocker.regras.Modo
import com.luizvieira11.brainrotblocker.regras.ajustarLimite
import com.luizvieira11.brainrotblocker.regras.arredondarMinuto
import com.luizvieira11.brainrotblocker.regras.consumoHoje
import com.luizvieira11.brainrotblocker.regras.contarItens
import com.luizvieira11.brainrotblocker.regras.dataLocal
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

fun nomeDoModo(modo: Modo): StringResource = when (modo) {
    Modo.SEMPRE -> Res.string.modo_sempre
    Modo.HORARIOS -> Res.string.modo_horarios
    Modo.LIMITE_DIARIO -> Res.string.modo_limite
}

fun iconeDoModo(modo: Modo): DrawableResource = when (modo) {
    Modo.SEMPRE -> Res.drawable.ic_all_inclusive
    Modo.HORARIOS -> Res.drawable.ic_schedule
    Modo.LIMITE_DIARIO -> Res.drawable.ic_timer
}

/** DESIGN 5.4. */
@Composable
fun QuandoBloquear(sistema: Sistema, estado: EstadoApp, aoVoltar: () -> Unit) {
    val config = estado.rascunho
    val itens = contarItens(config.recursos)
    val curto = if (itens == 1) {
        stringResource(Res.string.curto_um)
    } else {
        stringResource(Res.string.curto_varios, itens)
    }

    Estrutura(
        stringResource(Res.string.bloqueio),
        aoVoltar,
        rodape = {
            RodapeAcao(
                "${stringResource(nomeDoModo(config.modo))} · $curto",
                stringResource(if (estado.fluxo.primeiroUso) Res.string.ativar else Res.string.salvar_bloqueio),
                { estado.salvar(sistema) },
                habilitado = podeSalvar(config),
            )
        },
    ) {
        BarraPassos(2)
        Text(
            stringResource(Res.string.quando_pergunta),
            Modifier.semantics { heading() },
            style = MaterialTheme.typography.headlineMedium,
        )
        Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Modo.entries.forEach { modo ->
                CartaoModo(modo, modo == config.modo) { estado.mudar(estado.rascunho.copy(modo = modo)) }
            }
        }
        when (config.modo) {
            Modo.SEMPRE -> Unit
            Modo.HORARIOS -> Horarios(sistema.hora24, config, estado::mudar)
            Modo.LIMITE_DIARIO -> Limite(sistema, config, estado::mudar)
        }
    }
}

@Composable
private fun CartaoModo(modo: Modo, escolhido: Boolean, aoEscolher: () -> Unit) {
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
            Icon(painterResource(iconeDoModo(modo)), null)
            Column(Modifier.weight(1f)) {
                Text(stringResource(nomeDoModo(modo)), style = MaterialTheme.typography.titleMedium)
                Text(
                    stringResource(
                        when (modo) {
                            Modo.SEMPRE -> Res.string.modo_sempre_apoio
                            Modo.HORARIOS -> Res.string.modo_horarios_apoio
                            Modo.LIMITE_DIARIO -> Res.string.modo_limite_apoio
                        },
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

@Composable
private fun Erro(texto: StringResource) {
    Text(stringResource(texto), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
}

/** DESIGN 4.7: os dias valem para todos os horários. */
@Composable
private fun Horarios(h24: Boolean, config: ConfigBloqueio, aoMudar: (ConfigBloqueio) -> Unit) {
    val dias = config.faixas.first().dias
    // Índice da faixa e se é o início.
    var editando by remember { mutableStateOf<Pair<Int, Boolean>?>(null) }
    fun trocar(indice: Int, faixa: Faixa) =
        aoMudar(config.copy(faixas = config.faixas.mapIndexed { i, f -> if (i == indice) faixa else f }))

    Dias(dias) { novos -> aoMudar(config.copy(faixas = config.faixas.map { it.copy(dias = novos) })) }
    if (dias.isEmpty()) Erro(Res.string.escolha_um_dia)

    config.faixas.forEachIndexed { indice, faixa ->
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                FlowRow(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(stringResource(Res.string.das), Modifier.align(Alignment.CenterVertically))
                    TextButton(onClick = { editando = indice to true }) { Text(horaTexto(faixa.inicioMin, h24)) }
                    Text(stringResource(Res.string.as_horas), Modifier.align(Alignment.CenterVertically))
                    TextButton(onClick = { editando = indice to false }) { Text(horaTexto(faixa.fimMin, h24)) }
                }
                // Sem faixa nenhuma, "Em horários" nunca bloquearia: a última fica.
                if (config.faixas.size > 1) {
                    IconButton(onClick = { aoMudar(config.copy(faixas = config.faixas - faixa)) }) {
                        Icon(painterResource(Res.drawable.ic_delete), stringResource(Res.string.apagar_horario))
                    }
                }
            }
            if (faixa.inicioMin == faixa.fimMin) {
                Erro(Res.string.horarios_iguais)
            } else if (faixa.fimMin < faixa.inicioMin) {
                Text(stringResource(Res.string.termina_dia_seguinte), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
    if (config.faixas.size < 10) {
        TextButton(onClick = { aoMudar(config.copy(faixas = config.faixas + Faixa(8 * 60, 22 * 60, dias))) }) {
            Icon(painterResource(Res.drawable.ic_add), null)
            Text(stringResource(Res.string.adicionar_horario), Modifier.padding(start = 8.dp))
        }
    }

    editando?.let { (indice, inicio) ->
        val faixa = config.faixas[indice]
        Relogio(if (inicio) faixa.inicioMin else faixa.fimMin, h24, { editando = null }) { minuto ->
            trocar(indice, if (inicio) faixa.copy(inicioMin = minuto) else faixa.copy(fimMin = minuto))
            editando = null
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Relogio(minuto: Int, h24: Boolean, aoCancelar: () -> Unit, aoEscolher: (Int) -> Unit) {
    val relogio = rememberTimePickerState(minuto / 60, minuto % 60, h24)
    AlertDialog(
        onDismissRequest = aoCancelar,
        confirmButton = {
            TextButton(onClick = { aoEscolher(arredondarMinuto(relogio.hour * 60 + relogio.minute)) }) {
                Text(stringResource(Res.string.ok))
            }
        },
        dismissButton = { TextButton(onClick = aoCancelar) { Text(stringResource(Res.string.cancelar)) } },
        text = { Column(Modifier.verticalScroll(rememberScrollState())) { TimePicker(relogio) } },
    )
}

private val DOMINGO_PRIMEIRO = listOf(DiaSemana.DOM) + DiaSemana.entries.dropLast(1)
private val UTEIS = DiaSemana.entries.take(5).toSet()

@Composable
private fun Dias(marcados: Set<DiaSemana>, aoMudar: (Set<DiaSemana>) -> Unit) {
    val letras = stringResource(Res.string.dias_letras).split(",")
    val nomes = stringResource(Res.string.dias_nomes).split(",")
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(
            Res.string.todos_dias to DiaSemana.entries.toSet(),
            Res.string.dias_uteis to UTEIS,
            Res.string.fim_de_semana to DiaSemana.entries.toSet() - UTEIS,
        ).forEach { (rotulo, dias) ->
            SuggestionChip(onClick = { aoMudar(dias) }, label = { Text(stringResource(rotulo)) })
        }
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        DOMINGO_PRIMEIRO.forEach { dia ->
            val nome = nomes[dia.ordinal]
            FilterChip(
                selected = dia in marcados,
                onClick = { aoMudar(if (dia in marcados) marcados - dia else marcados + dia) },
                label = {
                    Text(
                        letras[dia.ordinal],
                        Modifier.fillMaxWidth().semantics { contentDescription = nome },
                        textAlign = TextAlign.Center,
                    )
                },
                modifier = Modifier.widthIn(min = 48.dp, max = 48.dp).heightIn(min = 48.dp),
                shape = MaterialTheme.shapes.extraSmall,
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                ),
            )
        }
    }
}

/** DESIGN 4.8: segurar o botão anda sozinho. */
@Composable
internal fun BotaoPasso(icone: DrawableResource, descricao: String, aoPassar: () -> Unit) {
    val toques = remember { MutableInteractionSource() }
    val apertado by toques.collectIsPressedAsState()
    val passar by rememberUpdatedState(aoPassar)
    var repetiu by remember { mutableStateOf(false) }
    LaunchedEffect(apertado) {
        if (!apertado) return@LaunchedEffect
        repetiu = false
        delay(500)
        while (true) {
            repetiu = true
            passar()
            delay(100)
        }
    }
    // O clique chega ao soltar: depois de repetir, não soma mais um.
    FilledTonalIconButton(onClick = { if (!repetiu) passar() else repetiu = false }, interactionSource = toques) {
        Icon(painterResource(icone), descricao)
    }
}

@Composable
private fun Limite(sistema: Sistema, config: ConfigBloqueio, aoMudar: (ConfigBloqueio) -> Unit) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterHorizontally),
    ) {
        BotaoPasso(Res.drawable.ic_remove, stringResource(Res.string.diminuir)) {
            aoMudar(config.copy(limiteMin = ajustarLimite(config.limiteMin, -1)))
        }
        Text(
            stringResource(Res.string.minutos, config.limiteMin),
            style = MaterialTheme.typography.displaySmall.copy(fontFeatureSettings = "tnum"),
        )
        BotaoPasso(Res.drawable.ic_add, stringResource(Res.string.aumentar)) {
            aoMudar(config.copy(limiteMin = ajustarLimite(config.limiteMin, 1)))
        }
    }
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
        listOf(15, 30, 60).forEach { minutos ->
            SuggestionChip(
                onClick = { aoMudar(config.copy(limiteMin = minutos)) },
                label = { Text(stringResource(Res.string.minutos, minutos)) },
            )
        }
    }
    Dias(config.diasLimite) { aoMudar(config.copy(diasLimite = it)) }
    if (config.diasLimite.isEmpty()) Erro(Res.string.escolha_um_dia)
    Text(stringResource(Res.string.dias_nao_marcados), style = MaterialTheme.typography.bodyMedium)

    val agora = sistema.agoraEpochMs()
    val hoje = dataLocal(agora, sistema.offsetFusoMin(agora)).dia
    val usados = (consumoHoje(sistema.tempoAtual(), hoje) / MINUTO_MS).toInt()
    Text(stringResource(Res.string.hoje_usados, usados), style = MaterialTheme.typography.bodyMedium)
    BarraConsumo(usados, config.limiteMin)
}

/** DESIGN 4.8: acima de 80% em `warning`; no limite, cheia em `error`. */
@Composable
fun BarraConsumo(usados: Int, limite: Int) {
    val parte = (usados.toFloat() / limite).coerceIn(0f, 1f)
    LinearProgressIndicator(
        progress = { parte },
        modifier = Modifier.fillMaxWidth(),
        color = when {
            parte >= 1f -> MaterialTheme.colorScheme.error
            parte > 0.8f -> LocalCores.current.warning
            else -> MaterialTheme.colorScheme.primary
        },
    )
}

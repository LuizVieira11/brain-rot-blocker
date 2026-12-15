package com.luizvieira11.brainrotblocker.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import brainrotblocker.shared.generated.resources.*
import com.luizvieira11.brainrotblocker.regras.CotaPausas
import com.luizvieira11.brainrotblocker.regras.MAX_PAUSAS_POR_DURACAO
import com.luizvieira11.brainrotblocker.regras.MetodoSites
import com.luizvieira11.brainrotblocker.regras.problemaSites
import com.luizvieira11.brainrotblocker.regras.Operacao
import com.luizvieira11.brainrotblocker.regras.pausasDesligadas
import com.luizvieira11.brainrotblocker.regras.Tema
import com.luizvieira11.brainrotblocker.regras.temSenha
import com.luizvieira11.brainrotblocker.sites.dnsEstritoConflitaComVpn
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** DESIGN 5.9. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Ajustes(sistema: Sistema, estado: EstadoApp, tema: Tema, aoVoltar: () -> Unit, aoEscolherTema: (Tema) -> Unit) {
    val permissoes = permissoesAtuais(sistema)
    val ativa = stringResource(Res.string.ativa)
    val desligada = stringResource(Res.string.desligada)
    Estrutura(stringResource(Res.string.ajustes), aoVoltar) {
        Secao(Res.string.protecao)
        Protecao(sistema, estado)

        Secao(Res.string.permissoes)
        Grupo {
            LinhaPermissao(
                Res.drawable.ic_accessibility_new,
                stringResource(Res.string.perm_acessibilidade),
                permissoes.acessibilidade,
                if (permissoes.acessibilidade) ativa else desligada,
                // Ligar passa antes pela divulgação (spec 3.1).
                aoTocar = {
                    if (permissoes.acessibilidade) {
                        sistema.abrirAcessibilidade()
                    } else {
                        estado.fluxo = estado.fluxo.abrirDivulgacao()
                    }
                },
                alerta = !permissoes.acessibilidade,
            )
            Divisor()
            LinhaPermissao(
                Res.drawable.ic_battery_saver,
                stringResource(Res.string.bateria_sem_restricao),
                permissoes.bateriaLiberada,
                if (permissoes.bateriaLiberada) ativa else desligada,
                aoTocar = sistema::abrirBateria,
                alerta = !permissoes.bateriaLiberada,
            )
        }

        Secao(Res.string.aparencia)
        Grupo {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Icon(painterResource(Res.drawable.ic_dark_mode), null)
                    Text(stringResource(Res.string.tema), style = MaterialTheme.typography.bodyLarge)
                }
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    Tema.entries.forEachIndexed { indice, opcao ->
                        SegmentedButton(
                            selected = opcao == tema,
                            onClick = { aoEscolherTema(opcao) },
                            shape = SegmentedButtonDefaults.itemShape(indice, Tema.entries.size),
                            icon = {},
                        ) {
                            Text(
                                stringResource(
                                    when (opcao) {
                                        Tema.SISTEMA -> Res.string.tema_sistema
                                        Tema.CLARO -> Res.string.tema_claro
                                        Tema.ESCURO -> Res.string.tema_escuro
                                    },
                                ),
                            )
                        }
                    }
                }
            }
            if (sistema.android13) {
                Divisor()
                LinhaPermissao(
                    Res.drawable.ic_translate,
                    stringResource(Res.string.idioma),
                    ativa = false,
                    valor = stringResource(Res.string.do_aparelho),
                    aoTocar = sistema::abrirIdioma,
                )
            }
        }

        Secao(Res.string.sobre)
        Grupo {
            Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Icon(painterResource(Res.drawable.ic_info), null)
                Text(
                    stringResource(Res.string.versao, sistema.versaoApp),
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        }
    }
}

/** RN-41, RN-45 e RN-46. */
@Composable
private fun Protecao(sistema: Sistema, estado: EstadoApp) {
    fun senhaDefinida() = temSenha(sistema.lerSenha(), sistema.tempoAtual().tma)
    var definida by remember { mutableStateOf(senhaDefinida()) }
    // Relido a cada segundo: muda nas telas do sistema, e a remoção pelo app demora a valer.
    val tique = cadaSegundo()
    val admin = remember(tique) { estado.adminLigado(sistema) }
    LifecycleResumeEffect(sistema) {
        definida = senhaDefinida()
        onPauseOrDispose {}
    }
    val cota = remember(tique) { sistema.lerConfig()?.pausas }
    var editandoPausas by rememberSaveable { mutableStateOf(false) }
    val sites = remember(tique) {
        sistema.lerConfig()?.let { config ->
            val vpnAtiva = sistema.vpnAtiva()
            val problema = problemaSites(
                config.metodoSites,
                dnsAtual(sistema, config),
                sistema.lerSites(),
                false,
                vpnAtiva,
                conflitoDns = vpnAtiva && dnsEstritoConflitaComVpn(sistema.dnsPrivado()),
            )
            config.metodoSites to (problema != null)
        }
    }
    Grupo {
        LinhaPermissao(
            Res.drawable.ic_shield_lock,
            stringResource(Res.string.senha_controle),
            ativa = false,
            valor = stringResource(if (definida) Res.string.definida else Res.string.nao_definida),
            aoTocar = { estado.pedir(Operacao.SENHA, sistema) { estado.fluxo = estado.fluxo.abrirSenha() } },
        )
        if (cota != null) {
            Divisor()
            LinhaPermissao(
                Res.drawable.ic_pause_circle,
                stringResource(Res.string.pausas),
                ativa = false,
                valor = when {
                    cota.semLimite -> stringResource(Res.string.sem_limite)
                    pausasDesligadas(cota) -> stringResource(Res.string.pausas_desligadas)
                    else -> stringResource(Res.string.pausas_por_dia, cota.porDuracao.values.sum())
                },
                aoTocar = { editandoPausas = true },
            )
        }
        sites?.let { (metodo, problema) ->
            Divisor()
            LinhaPermissao(
                Res.drawable.ic_language,
                stringResource(Res.string.sites_titulo),
                ativa = false,
                valor = stringResource(
                    when (metodo) {
                        MetodoSites.DNS_PRIVADO -> Res.string.dns_privado
                        MetodoSites.VPN_LOCAL -> Res.string.vpn_titulo
                        MetodoSites.NENHUM -> Res.string.desligada
                    },
                ),
                // RN-41: abre livre; a senha é pedida ao salvar.
                aoTocar = { estado.fluxo = estado.fluxo.abrirSites() },
                alerta = problema,
            )
        }
        Divisor()
        // Sem senha, desligar não pede nada; ligar só com senha.
        val habilitado = definida || admin
        Row(
            Modifier.fillMaxWidth()
                .toggleable(value = admin, enabled = habilitado, role = Role.Switch) {
                    if (admin) {
                        estado.pedir(Operacao.DESLIGAR_ADMIN, sistema) { estado.desligarAdmin(sistema) }
                    } else {
                        estado.pedir(Operacao.LIGAR_ADMIN, sistema, sistema::ativarAdmin)
                    }
                }
                .heightIn(min = 72.dp).padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Icon(
                painterResource(Res.drawable.ic_admin_panel_settings),
                null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Column(Modifier.weight(1f)) {
                Text(stringResource(Res.string.dificultar_desinstalacao), style = MaterialTheme.typography.bodyLarge)
                Text(
                    stringResource(if (habilitado) Res.string.dificultar_texto else Res.string.defina_senha_primeiro),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            Switch(checked = admin, onCheckedChange = null, enabled = habilitado)
        }
        if (definida) {
            Divisor()
            LinhaPermissao(
                Res.drawable.ic_history,
                stringResource(Res.string.historico),
                ativa = false,
                valor = "",
                aoTocar = { estado.pedir(Operacao.HISTORICO, sistema) { estado.fluxo = estado.fluxo.abrirHistorico() } },
            )
        }
    }
    if (editandoPausas && cota != null) {
        DialogoPausas(cota, definida, { editandoPausas = false }) { nova ->
            editandoPausas = false
            estado.salvarPausas(sistema, nova)
        }
    }
}

/** RN-27 e DESIGN 5.9. */
@Composable
private fun DialogoPausas(inicial: CotaPausas, temSenha: Boolean, aoFechar: () -> Unit, aoSalvar: (CotaPausas) -> Unit) {
    var quantidades by remember { mutableStateOf(inicial.porDuracao) }
    var semLimite by remember { mutableStateOf(inicial.semLimite) }
    AlertDialog(
        onDismissRequest = aoFechar,
        title = { Text(stringResource(Res.string.pausas_titulo)) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (!semLimite) {
                    quantidades.forEach { (minutos, vezes) ->
                        val duracao = stringResource(Res.string.minutos, minutos)
                        fun passar(passo: Int) {
                            val nova = (quantidades.getValue(minutos) + passo).coerceIn(0, MAX_PAUSAS_POR_DURACAO)
                            quantidades = quantidades + (minutos to nova)
                        }
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(duracao, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                            BotaoPasso(Res.drawable.ic_remove, "${stringResource(Res.string.diminuir)} $duracao") {
                                passar(-1)
                            }
                            Text(
                                vezes.toString(),
                                Modifier.widthIn(min = 40.dp),
                                textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                            )
                            BotaoPasso(Res.drawable.ic_add, "${stringResource(Res.string.aumentar)} $duracao") {
                                passar(1)
                            }
                        }
                    }
                }
                Row(
                    Modifier.fillMaxWidth()
                        .toggleable(value = semLimite, role = Role.Switch) { semLimite = it }
                        .heightIn(min = 48.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(stringResource(Res.string.sem_limite), Modifier.weight(1f))
                    Switch(checked = semLimite, onCheckedChange = null)
                }
                if (semLimite) {
                    Text(
                        stringResource(Res.string.sem_limite_aviso),
                        color = LocalCores.current.warning,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                if (temSenha) {
                    Text(stringResource(Res.string.pausas_regra_senha), style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { aoSalvar(CotaPausas(quantidades, semLimite)) }) {
                Text(stringResource(Res.string.salvar))
            }
        },
        dismissButton = { TextButton(onClick = aoFechar) { Text(stringResource(Res.string.cancelar)) } },
    )
}

@Composable
private fun Secao(titulo: StringResource) {
    Text(stringResource(titulo), Modifier.semantics { heading() }, style = MaterialTheme.typography.titleSmall)
}

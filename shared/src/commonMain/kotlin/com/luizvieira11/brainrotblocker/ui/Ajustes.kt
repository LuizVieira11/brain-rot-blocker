package com.luizvieira11.brainrotblocker.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.padding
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
import com.luizvieira11.brainrotblocker.regras.Operacao
import com.luizvieira11.brainrotblocker.regras.Tema
import com.luizvieira11.brainrotblocker.regras.temSenha
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** DESIGN 5.9. "Proteção de sites" entra na Etapa 9. */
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
    Grupo {
        LinhaPermissao(
            Res.drawable.ic_shield_lock,
            stringResource(Res.string.senha_controle),
            ativa = false,
            valor = stringResource(if (definida) Res.string.definida else Res.string.nao_definida),
            aoTocar = { estado.pedir(Operacao.SENHA, sistema) { estado.fluxo = estado.fluxo.abrirSenha() } },
        )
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
}

@Composable
private fun Secao(titulo: StringResource) {
    Text(stringResource(titulo), Modifier.semantics { heading() }, style = MaterialTheme.typography.titleSmall)
}

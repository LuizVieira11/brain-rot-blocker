package com.luizvieira11.brainrotblocker.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import brainrotblocker.shared.generated.resources.*
import com.luizvieira11.brainrotblocker.regras.Tema
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** DESIGN 5.9: nesta etapa, só Permissões, Aparência e Sobre. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Ajustes(sistema: Sistema, estado: EstadoApp, tema: Tema, aoVoltar: () -> Unit, aoEscolherTema: (Tema) -> Unit) {
    val permissoes = permissoesAtuais(sistema)
    val ativa = stringResource(Res.string.ativa)
    val desligada = stringResource(Res.string.desligada)
    Estrutura(stringResource(Res.string.ajustes), aoVoltar) {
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

@Composable
private fun Secao(titulo: StringResource) {
    Text(stringResource(titulo), Modifier.semantics { heading() }, style = MaterialTheme.typography.titleSmall)
}

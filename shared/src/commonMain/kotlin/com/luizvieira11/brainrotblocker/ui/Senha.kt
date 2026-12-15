package com.luizvieira11.brainrotblocker.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentDataType
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDataType
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import brainrotblocker.shared.generated.resources.*
import com.luizvieira11.brainrotblocker.regras.EstadoSenha
import com.luizvieira11.brainrotblocker.regras.FaltaSenha
import com.luizvieira11.brainrotblocker.regras.MINUTO_MS
import com.luizvieira11.brainrotblocker.regras.Operacao
import com.luizvieira11.brainrotblocker.regras.TipoEvento
import com.luizvieira11.brainrotblocker.regras.campoSenha
import com.luizvieira11.brainrotblocker.regras.cancelarEsqueci
import com.luizvieira11.brainrotblocker.regras.contagem
import com.luizvieira11.brainrotblocker.regras.emEspera
import com.luizvieira11.brainrotblocker.regras.esqueciRestanteMs
import com.luizvieira11.brainrotblocker.regras.faltas
import com.luizvieira11.brainrotblocker.regras.iniciarEsqueci
import com.luizvieira11.brainrotblocker.regras.senhaValida
import com.luizvieira11.brainrotblocker.regras.temSenha
import com.luizvieira11.brainrotblocker.regras.tentar
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** Muda a cada segundo com a tela à frente, para as contagens andarem. */
@Composable
internal fun cadaSegundo(): Int {
    var volta by remember { mutableIntStateOf(0) }
    val dono = LocalLifecycleOwner.current
    LaunchedEffect(dono) {
        dono.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                volta++
                delay(1000)
            }
        }
    }
    return volta
}

/** DESIGN 4.9. Fora do autofill: `None` impede a sessão ao focar; a `MainActivity` tira a estrutura. */
@Composable
private fun CampoDeSenha(
    valor: String,
    aoMudar: (String) -> Unit,
    rotulo: String,
    aoConcluir: () -> Unit,
    habilitado: Boolean = true,
    erro: Boolean = false,
    apoio: String? = null,
) {
    var visivel by remember { mutableStateOf(false) }
    OutlinedTextField(
        value = valor,
        onValueChange = aoMudar,
        modifier = Modifier.fillMaxWidth().semantics { contentDataType = ContentDataType.None },
        enabled = habilitado,
        label = { Text(rotulo) },
        leadingIcon = { Icon(painterResource(Res.drawable.ic_password), null) },
        trailingIcon = {
            IconButton(onClick = { visivel = !visivel }) {
                Icon(
                    painterResource(if (visivel) Res.drawable.ic_visibility_off else Res.drawable.ic_visibility),
                    stringResource(if (visivel) Res.string.ocultar_senha else Res.string.mostrar_senha),
                )
            }
        },
        supportingText = apoio?.let { { Text(it, Modifier.semantics { liveRegion = LiveRegionMode.Polite }) } },
        isError = erro,
        visualTransformation = if (visivel) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(
            autoCorrectEnabled = false,
            keyboardType = KeyboardType.Password,
            imeAction = ImeAction.Done,
        ),
        keyboardActions = KeyboardActions(onDone = { aoConcluir() }),
        singleLine = true,
        shape = MaterialTheme.shapes.small,
    )
}

@Composable
private fun IconeGrande(icone: DrawableResource) {
    Icon(painterResource(icone), null, Modifier.size(40.dp), MaterialTheme.colorScheme.primary)
}

@Composable
private fun nomeDaFalta(falta: FaltaSenha): String = stringResource(
    when (falta) {
        FaltaSenha.TAMANHO -> Res.string.falta_tamanho
        FaltaSenha.MAIUSCULA -> Res.string.falta_maiuscula
        FaltaSenha.NUMERO -> Res.string.falta_numero
        FaltaSenha.ESPECIAL -> Res.string.falta_especial
    },
)

/** DESIGN 5.7 "Definir": criar, trocar ou remover. A senha digitada nunca é salva no estado da tela. */
@Composable
fun SenhaTela(sistema: Sistema, estado: EstadoApp, aoVoltar: () -> Unit) {
    var senha by remember { mutableStateOf("") }
    var repetida by remember { mutableStateOf("") }
    var ocupado by remember { mutableStateOf(false) }
    val tinhaSenha = remember { temSenha(sistema.lerSenha(), sistema.tempoAtual().tma) }
    val escopo = rememberCoroutineScope()

    fun definir() {
        if (ocupado || !senhaValida(senha, repetida)) return
        // RN-42: com senha definida, esta tela só abre depois dela.
        ocupado = true
        escopo.launch {
            sistema.salvarSenha(sistema.criarSenha(senha))
            estado.senhaCriada = !tinhaSenha
            estado.fluxo = estado.fluxo.avancar()
        }
    }

    Estrutura(stringResource(Res.string.senha_controle), aoVoltar) {
        IconeGrande(Res.drawable.ic_shield_lock)
        Text(stringResource(Res.string.senha_passe), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(Res.string.senha_explica), style = MaterialTheme.typography.bodyLarge)
        val pendentes = faltas(senha)
        CampoDeSenha(
            senha,
            { senha = it },
            stringResource(Res.string.campo_senha),
            ::definir,
            apoio = when {
                senha.isEmpty() -> stringResource(Res.string.senha_requisitos)
                pendentes.isEmpty() -> null
                else -> pendentes.map { nomeDaFalta(it) }.joinToString("\n")
            },
        )
        val diferentes = repetida.isNotEmpty() && repetida != senha
        CampoDeSenha(
            repetida,
            { repetida = it },
            stringResource(Res.string.campo_repetir),
            ::definir,
            erro = diferentes,
            apoio = if (diferentes) stringResource(Res.string.senhas_diferentes) else null,
        )
        BotaoGradiente(
            stringResource(if (tinhaSenha) Res.string.trocar_senha else Res.string.definir_senha),
            ::definir,
            Modifier.align(Alignment.End),
            habilitado = senhaValida(senha, repetida),
            carregando = ocupado,
        )
        if (estado.fluxo.primeiroUso) {
            TextButton(onClick = { estado.fluxo = estado.fluxo.avancar() }, Modifier.align(Alignment.End)) {
                Text(stringResource(Res.string.agora_nao))
            }
        }
        if (tinhaSenha) {
            TextButton(
                onClick = {
                    sistema.salvarSenha(EstadoSenha())
                    aoVoltar()
                },
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
            ) { Text(stringResource(Res.string.remover_senha)) }
        }
    }
}

/** DESIGN 5.7 "Pedir". */
@Composable
fun PedirSenha(sistema: Sistema, estado: EstadoApp, aoVoltar: () -> Unit) {
    val volta = cadaSegundo()
    var digitada by remember { mutableStateOf("") }
    var ocupado by remember { mutableStateOf(false) }
    var errou by remember { mutableStateOf(false) }
    val escopo = rememberCoroutineScope()
    val (senha, tma) = remember(volta, ocupado) { sistema.lerSenha() to sistema.tempoAtual().tma }
    val campo = campoSenha(senha, tma)

    // A espera de 48 h venceu com a tela aberta: não há o que pedir.
    val semSenha = !temSenha(senha, tma)
    LaunchedEffect(semSenha) { if (semSenha) aoVoltar() }

    fun confirmar() {
        if (ocupado || digitada.isEmpty()) return
        ocupado = true
        escopo.launch {
            val antes = sistema.lerSenha()
            if (!emEspera(antes, sistema.tempoAtual().tma)) {
                val certa = sistema.confereSenha(digitada, antes)
                val agora = sistema.tempoAtual().tma
                val atual = sistema.lerSenha()
                // A senha pode ter mudado durante o cálculo.
                if (atual.hash == antes.hash) {
                    sistema.salvarSenha(tentar(atual, certa, agora))
                    errou = !certa
                    digitada = ""
                    if (certa) estado.concluirPedido(sistema, agora)
                }
            }
            ocupado = false
        }
    }

    Estrutura("", aoVoltar, iconeVoltar = Res.drawable.ic_close, descricaoVoltar = Res.string.fechar) {
        IconeGrande(Res.drawable.ic_lock)
        Text(stringResource(Res.string.digite_senha), style = MaterialTheme.typography.headlineMedium)
        val motivo = when (estado.pendente) {
            Operacao.PAUSAR -> stringResource(Res.string.para_pausar, estado.minutosPausa)
            Operacao.SALVAR_BLOQUEIO -> stringResource(Res.string.para_salvar)
            Operacao.DESLIGAR_ADMIN -> stringResource(Res.string.para_desligar_admin)
            Operacao.SENHA -> stringResource(Res.string.para_senha)
            Operacao.HISTORICO -> stringResource(Res.string.para_historico)
            Operacao.PAUSAS -> stringResource(Res.string.para_pausas)
            Operacao.SITES -> stringResource(Res.string.para_sites)
            Operacao.DESLIGAR_VPN -> stringResource(Res.string.para_desligar_vpn)
            Operacao.REMOVER_SITE -> stringResource(Res.string.para_remover_site)
            else -> null
        }
        if (motivo != null) Text(motivo, style = MaterialTheme.typography.bodyLarge)
        CampoDeSenha(
            digitada,
            { digitada = it },
            stringResource(Res.string.campo_senha),
            ::confirmar,
            habilitado = campo.habilitado,
            erro = errou,
            apoio = if (errou && campo.habilitado) {
                campo.tentativasRestantes?.let { stringResource(Res.string.tentativas_restantes, it) }
                    ?: stringResource(Res.string.senha_incorreta)
            } else {
                null
            },
        )
        campo.esperaRestanteMs?.let { restante ->
            // O TalkBack anuncia por minuto, não a cada segundo (DESIGN 6).
            val porMinuto = stringResource(
                Res.string.tente_em,
                contagem((restante + MINUTO_MS - 1) / MINUTO_MS * MINUTO_MS),
            )
            Row(
                Modifier.clearAndSetSemantics {
                    contentDescription = porMinuto
                    liveRegion = LiveRegionMode.Polite
                },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(painterResource(Res.drawable.ic_lock_clock), null, Modifier.padding(end = 8.dp))
                Text(
                    stringResource(Res.string.tente_em, contagem(restante)),
                    style = MaterialTheme.typography.bodyLarge.copy(fontFeatureSettings = "tnum"),
                )
            }
        }
        BotaoGradiente(
            stringResource(Res.string.confirmar),
            ::confirmar,
            Modifier.align(Alignment.End),
            habilitado = campo.habilitado && digitada.isNotEmpty(),
            carregando = ocupado,
        )
        TextButton(onClick = { estado.fluxo = estado.fluxo.abrirEsqueci() }) {
            Text(stringResource(Res.string.esqueci_senha))
        }
    }
}

/** RN-44 e DESIGN 5.7 "Esquecida". */
@Composable
fun Esqueci(sistema: Sistema, estado: EstadoApp, aoVoltar: () -> Unit) {
    var volta by remember { mutableIntStateOf(0) }
    val tique = cadaSegundo()
    val (senha, tma) = remember(tique, volta) { sistema.lerSenha() to sistema.tempoAtual().tma }
    Estrutura(stringResource(Res.string.esqueci_senha), aoVoltar) {
        IconeGrande(Res.drawable.ic_lock_clock)
        val restante = esqueciRestanteMs(senha, tma)
        when {
            !temSenha(senha, tma) -> Text(
                stringResource(Res.string.senha_foi_removida),
                style = MaterialTheme.typography.bodyLarge,
            )
            restante == null -> {
                Text(stringResource(Res.string.esqueci_explica), style = MaterialTheme.typography.bodyLarge)
                Text(stringResource(Res.string.esqueci_bloqueado), style = MaterialTheme.typography.bodyLarge)
                Text(stringResource(Res.string.esqueci_desligado), style = MaterialTheme.typography.bodyLarge)
                BotaoGradiente(
                    stringResource(Res.string.comecar_espera),
                    {
                        val atual = sistema.lerSenha()
                        if (atual.esqueciInicioTma == null) sistema.registrar(TipoEvento.ESQUECI_INICIADA)
                        sistema.salvarSenha(iniciarEsqueci(atual, sistema.tempoAtual().tma))
                        volta++
                    },
                    Modifier.align(Alignment.End),
                )
            }
            else -> {
                Text(stringResource(Res.string.removida_em), style = MaterialTheme.typography.titleMedium)
                Text(
                    contagem(restante),
                    style = MaterialTheme.typography.displaySmall.copy(fontFeatureSettings = "tnum"),
                )
                Text(stringResource(Res.string.esqueci_desligado), style = MaterialTheme.typography.bodyLarge)
                OutlinedButton(
                    onClick = {
                        estado.pedir(Operacao.CANCELAR_ESPERA, sistema) {
                            sistema.salvarSenha(cancelarEsqueci(sistema.lerSenha()))
                            volta++
                        }
                    },
                ) { Text(stringResource(Res.string.cancelar_espera)) }
            }
        }
    }
}

/** RN-46: do mais novo ao mais antigo. */
@Composable
fun Historico(sistema: Sistema, aoVoltar: () -> Unit) {
    val eventos = remember { sistema.lerHistorico().asReversed() }
    Estrutura(stringResource(Res.string.historico), aoVoltar) {
        if (eventos.isEmpty()) {
            Text(stringResource(Res.string.nenhum_evento), style = MaterialTheme.typography.bodyLarge)
            return@Estrutura
        }
        Grupo {
            eventos.forEachIndexed { indice, evento ->
                if (indice > 0) Divisor()
                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Text(
                        stringResource(
                            when (evento.tipo) {
                                TipoEvento.ACESSIBILIDADE_DESLIGADA -> Res.string.evento_acessibilidade_desligada
                                TipoEvento.ACESSIBILIDADE_RELIGADA -> Res.string.evento_acessibilidade_religada
                                TipoEvento.ADMIN_DESATIVADO -> Res.string.evento_admin_desativado
                                TipoEvento.AJUSTE_HORA -> Res.string.evento_ajuste_hora
                                TipoEvento.DESBLOQUEIO_QUEBRADA -> Res.string.evento_desbloqueio_quebrada
                                TipoEvento.ESQUECI_INICIADA -> Res.string.evento_esqueci
                                TipoEvento.DNS_DESLIGADO -> Res.string.evento_dns_desligado
                                TipoEvento.VPN_DERRUBADA -> Res.string.evento_vpn_derrubada
                                TipoEvento.NAVEGADORES_BLOQUEADOS -> Res.string.evento_navegadores
                            },
                        ),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Text(
                        sistema.dataHora(evento.quandoEpochMs),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }
    }
}

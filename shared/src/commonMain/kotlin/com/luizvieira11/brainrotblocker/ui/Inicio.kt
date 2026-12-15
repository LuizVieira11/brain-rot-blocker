package com.luizvieira11.brainrotblocker.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import brainrotblocker.shared.generated.resources.*
import com.luizvieira11.brainrotblocker.deteccao.AppAlvo
import com.luizvieira11.brainrotblocker.regras.ConfigBloqueio
import com.luizvieira11.brainrotblocker.regras.CotaPausas
import com.luizvieira11.brainrotblocker.regras.DIA_MS
import com.luizvieira11.brainrotblocker.regras.DURACOES_PAUSA_MIN
import com.luizvieira11.brainrotblocker.regras.EstadoGeral
import com.luizvieira11.brainrotblocker.regras.EstadoTempo
import com.luizvieira11.brainrotblocker.regras.MINUTO_MS
import com.luizvieira11.brainrotblocker.regras.Operacao
import com.luizvieira11.brainrotblocker.regras.TipoEvento
import com.luizvieira11.brainrotblocker.regras.temSenha
import com.luizvieira11.brainrotblocker.regras.MetodoSites
import com.luizvieira11.brainrotblocker.regras.Modo
import com.luizvieira11.brainrotblocker.regras.navegadoresBloqueados
import com.luizvieira11.brainrotblocker.regras.problemaSites
import com.luizvieira11.brainrotblocker.sites.EstadoDns
import com.luizvieira11.brainrotblocker.sites.dnsEstritoConflitaComVpn
import com.luizvieira11.brainrotblocker.regras.Problema
import com.luizvieira11.brainrotblocker.regras.Recurso
import com.luizvieira11.brainrotblocker.regras.appsQuebrados
import com.luizvieira11.brainrotblocker.regras.consumoHoje
import com.luizvieira11.brainrotblocker.regras.contarItens
import com.luizvieira11.brainrotblocker.regras.dataLocal
import com.luizvieira11.brainrotblocker.regras.desbloquear
import com.luizvieira11.brainrotblocker.regras.estadoGeral
import com.luizvieira11.brainrotblocker.regras.fimDaPausaEpoch
import com.luizvieira11.brainrotblocker.regras.pausaAtiva
import com.luizvieira11.brainrotblocker.regras.pausar
import com.luizvieira11.brainrotblocker.regras.pausasDesligadas
import com.luizvieira11.brainrotblocker.regras.pausasRestantes
import com.luizvieira11.brainrotblocker.regras.problemas
import com.luizvieira11.brainrotblocker.regras.proximaMudanca
import com.luizvieira11.brainrotblocker.regras.retomar
import com.luizvieira11.brainrotblocker.regras.textoPausa
import com.luizvieira11.brainrotblocker.regras.vigente
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** O que a Início mostra, lido de uma vez. */
private data class Painel(
    val config: ConfigBloqueio,
    val tempo: EstadoTempo,
    val problemas: List<Problema>,
    val agoraEpochMs: Long,
    val offsetFusoMin: Int,
    val temSenha: Boolean,
    val dns: EstadoDns,
    val vpnAtiva: Boolean,
    val conflitoDns: Boolean,
)

private fun lerPainel(sistema: Sistema): Painel {
    val config = sistema.lerConfig() ?: ConfigBloqueio(emptySet())
    val permissoes = sistema.permissoes()
    val quebrados = appsQuebrados(config.recursos, sistema.lerSaude(), sistema::versaoInstalada)
    val agora = sistema.agoraEpochMs()
    val tempo = sistema.tempoAtual()
    val senha = temSenha(sistema.lerSenha(), tempo.tma)
    val sites = sistema.lerSites()
    val dns = dnsAtual(sistema, config)
    val vpnAtiva = sistema.vpnAtiva()
    val conflitoDns = vpnAtiva && dnsEstritoConflitaComVpn(sistema.dnsPrivado())
    // RN-58 depende da Acessibilidade.
    val navegadores = permissoes.acessibilidade && navegadoresBloqueados(senha, config.metodoSites, sites)
    return Painel(
        config,
        tempo,
        problemas(
            permissoes.acessibilidade,
            quebrados,
            !permissoes.bateriaLiberada,
            problemaSites(config.metodoSites, dns, sites, navegadores, vpnAtiva, conflitoDns),
        ),
        agora,
        sistema.offsetFusoMin(agora),
        senha,
        dns,
        vpnAtiva,
        conflitoDns,
    )
}

/** DESIGN 5.2. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Inicio(sistema: Sistema, estado: EstadoApp) {
    // Com a tela à frente, relê a cada segundo: a pausa acaba, o consumo anda e a permissão muda.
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
    val painel = remember(volta) { lerPainel(sistema) }
    val config = painel.config
    var folhaAberta by rememberSaveable { mutableStateOf(false) }
    val avisos = remember { SnackbarHostState() }
    val escopo = rememberCoroutineScope()

    LaunchedEffect(estado.bloqueioSalvo) {
        if (estado.bloqueioSalvo) {
            avisos.showSnackbar(getString(Res.string.bloqueio_salvo))
            estado.bloqueioSalvo = false
        }
    }

    fun pausarPor(minutos: Int) {
        val agora = sistema.agoraEpochMs()
        val offset = sistema.offsetFusoMin(agora)
        val cota = sistema.lerConfig()?.pausas ?: CotaPausas()
        // Ler, alterar e gravar sem suspender.
        val novo = pausar(sistema.tempoAtual(), minutos, dataLocal(agora, offset).dia, cota) ?: return
        sistema.salvarTempo(novo)
        volta++
        val fim = fimDaPausaEpoch(novo, agora) ?: return
        val h24 = sistema.hora24
        escopo.launch {
            val textos = textoPausa(horaTexto(dataLocal(fim, offset).minuto, h24))
            // A pessoa pode ter retomado enquanto o texto carregava.
            if (pausaAtiva(sistema.tempoAtual())) sistema.mostrarPausa(textos, fim)
        }
    }

    fun retomarAgora() {
        sistema.salvarTempo(retomar(sistema.tempoAtual()))
        sistema.cancelarPausa()
        volta++
        escopo.launch { avisos.showSnackbar(getString(Res.string.pausa_encerrada)) }
    }

    // A pausa pedida passou pela senha.
    LaunchedEffect(estado.pausaLiberada) {
        if (estado.pausaLiberada) {
            estado.pausaLiberada = false
            pausarPor(estado.minutosPausa)
        }
    }

    // RN-32 e RN-46: o histórico não repete a mesma queda.
    val semAcessibilidade = Problema.Acessibilidade in painel.problemas
    LaunchedEffect(semAcessibilidade) {
        if (semAcessibilidade) sistema.registrar(TipoEvento.ACESSIBILIDADE_DESLIGADA)
    }

    // RN-45: oferecido depois de criar a senha.
    var ofertaAdmin by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(estado.senhaCriada) {
        if (estado.senhaCriada) {
            estado.senhaCriada = false
            ofertaAdmin = !sistema.adminAtivo()
            escopo.launch { avisos.showSnackbar(getString(Res.string.senha_definida)) }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        stringResource(Res.string.marca),
                        Modifier.semantics { heading() },
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
                actions = {
                    IconButton(onClick = { estado.fluxo = estado.fluxo.abrirAjustes() }) {
                        Icon(painterResource(Res.drawable.ic_settings), stringResource(Res.string.ajustes))
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(avisos) },
    ) { margens ->
        Column(
            Modifier.fillMaxSize().padding(margens).verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Avisos(sistema, estado, painel) { volta++ }
            CartaoEstado(
                sistema,
                estado,
                painel,
                aoPausar = { folhaAberta = true },
                aoRetomar = { estado.pedir(Operacao.RETOMAR, sistema, ::retomarAgora) },
            )
            if (config.recursos.isNotEmpty()) {
                Text(
                    stringResource(Res.string.bloqueio),
                    Modifier.semantics { heading() },
                    style = MaterialTheme.typography.titleSmall,
                )
                CartaoBloqueio(sistema, painel) { estado.comecarEdicao(sistema) }
            }
            Text(
                stringResource(Res.string.sites),
                Modifier.semantics { heading() },
                style = MaterialTheme.typography.titleSmall,
            )
            Grupo {
                LinhaPermissao(
                    Res.drawable.ic_public_off,
                    stringResource(
                        when (config.metodoSites) {
                            MetodoSites.DNS_PRIVADO -> Res.string.sites_resumo_dns
                            MetodoSites.VPN_LOCAL -> Res.string.sites_resumo_vpn
                            MetodoSites.NENHUM -> Res.string.sites_resumo_desligada
                        },
                    ),
                    ativa = false,
                    valor = "",
                    aoTocar = { estado.fluxo = estado.fluxo.abrirSites() },
                )
            }
        }
    }

    if (folhaAberta) {
        val dia = dataLocal(painel.agoraEpochMs, painel.offsetFusoMin).dia
        val restantes = pausasRestantes(painel.tempo, dia, config.pausas)
        ModalBottomSheet(onDismissRequest = { folhaAberta = false }, shape = MaterialTheme.shapes.large) {
            FolhaPausa(restantes, pausasDesligadas(config.pausas)) { minutos ->
                folhaAberta = false
                estado.minutosPausa = minutos
                estado.pedir(Operacao.PAUSAR, sistema) { pausarPor(minutos) }
            }
        }
    }

    if (ofertaAdmin) {
        AlertDialog(
            onDismissRequest = { ofertaAdmin = false },
            title = { Text(stringResource(Res.string.admin_oferta_titulo)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(Res.string.dificultar_texto))
                    Text(stringResource(Res.string.admin_nada_mais))
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        ofertaAdmin = false
                        estado.pedir(Operacao.LIGAR_ADMIN, sistema, sistema::ativarAdmin)
                    },
                ) { Text(stringResource(Res.string.ativar)) }
            },
            dismissButton = {
                TextButton(onClick = { ofertaAdmin = false }) { Text(stringResource(Res.string.agora_nao)) }
            },
        )
    }
}

/** RN-63 e DESIGN 4.10: mais de um aviso vira uma linha que expande. */
@Composable
private fun Avisos(sistema: Sistema, estado: EstadoApp, painel: Painel, aoMudar: () -> Unit) {
    var expandido by rememberSaveable { mutableStateOf(false) }
    val lista = painel.problemas
    if (lista.size > 1) {
        Surface(
            Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            color = LocalCores.current.warningContainer,
            contentColor = LocalCores.current.onWarningContainer,
        ) {
            Row(
                Modifier.clickable(role = Role.Button) { expandido = !expandido }.heightIn(min = 56.dp)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(painterResource(Res.drawable.ic_warning), null)
                Text(
                    stringResource(Res.string.precisam_atencao, lista.size),
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.titleSmall,
                )
                Icon(painterResource(Res.drawable.ic_chevron_right), null)
            }
        }
    }
    if (lista.size > 1 && !expandido) return
    lista.forEach { problema ->
        when (problema) {
            Problema.Acessibilidade -> AvisoAcessibilidade { estado.fluxo = estado.fluxo.abrirDivulgacao() }
            is Problema.Quebrada -> {
                val nome = nomeDoApp(problema.app)
                Aviso(
                    Res.drawable.ic_warning,
                    stringResource(Res.string.quebrada_titulo, nome),
                    stringResource(Res.string.desbloquear_app, nome),
                    {
                        // RN-16: só as chaves deste app, sem senha.
                        estado.pedir(Operacao.DESBLOQUEAR_QUEBRADO, sistema) {
                            val recursos = desbloquear(
                                painel.config.recursos,
                                sistema.lerSaude(),
                                sistema::versaoInstalada,
                                problema.app,
                            )
                            sistema.salvarConfig(painel.config.copy(recursos = recursos))
                            sistema.registrar(TipoEvento.DESBLOQUEIO_QUEBRADA)
                            aoMudar()
                        }
                    },
                )
            }
            is Problema.Sites -> {
                if (problema.conflitoDns) {
                    Aviso(
                        Res.drawable.ic_dns,
                        stringResource(Res.string.vpn_conflito_dns_inicio_titulo),
                        stringResource(Res.string.abrir_configuracoes),
                        { sistema.abrirRede() },
                        texto = stringResource(
                            if (problema.navegadores) {
                                Res.string.aviso_navegadores_texto
                            } else {
                                Res.string.vpn_conflito_dns_inicio_texto
                            },
                        ),
                    )
                } else {
                    val eVpn = problema.metodo == MetodoSites.VPN_LOCAL
                    Aviso(
                        if (eVpn) Res.drawable.ic_vpn_lock else Res.drawable.ic_dns,
                        stringResource(if (eVpn) Res.string.aviso_vpn_titulo else Res.string.aviso_sites_titulo),
                        stringResource(if (problema.navegadores) Res.string.religar else Res.string.configurar),
                        // A tela abre livre: religar não pede senha.
                        {
                            val s = estado.fluxo.abrirSites()
                            estado.fluxo = if (eVpn) s.abrirVpn() else s.abrirDns()
                        },
                        texto = stringResource(
                            if (problema.navegadores) Res.string.aviso_navegadores_texto else Res.string.aviso_sites_texto,
                        ),
                    )
                }
            }
            Problema.Bateria -> Aviso(
                Res.drawable.ic_battery_saver,
                stringResource(Res.string.aviso_bateria),
                stringResource(Res.string.abrir_ajustes_bateria),
                sistema::abrirBateria,
                texto = stringResource(Res.string.aviso_bateria_texto),
            )
        }
    }
}

@Composable
private fun nomeDoApp(app: AppAlvo): String = stringResource(
    when (app) {
        AppAlvo.YOUTUBE -> Res.string.alvo_yt_app
        AppAlvo.INSTAGRAM -> Res.string.alvo_ig_app
        AppAlvo.TIKTOK -> Res.string.alvo_tiktok_app
    },
)

@Composable
private fun CartaoEstado(
    sistema: Sistema,
    estado: EstadoApp,
    painel: Painel,
    aoPausar: () -> Unit,
    aoRetomar: () -> Unit,
) {
    val cores = LocalCores.current
    val esquema = MaterialTheme.colorScheme
    val fimPausa = fimDaPausaEpoch(painel.tempo, painel.agoraEpochMs)
    val geral = estadoGeral(painel.problemas)
    when {
        painel.config.recursos.isEmpty() -> Cartao(esquema.surfaceContainerHigh, esquema.onSurface) {
            Titulo(stringResource(Res.string.nada_bloqueado))
            Text(stringResource(Res.string.nada_bloqueado_texto), style = MaterialTheme.typography.bodyLarge)
            BotaoGradiente(stringResource(Res.string.criar_bloqueio), { estado.comecarEdicao(sistema) })
        }
        geral == EstadoGeral.DESLIGADO -> Cartao(cores.warningContainer, cores.onWarningContainer) {
            Icon(painterResource(Res.drawable.ic_warning), null, Modifier.size(32.dp))
            Titulo(stringResource(Res.string.protecao_interrompida))
            Text(stringResource(Res.string.aviso_acessibilidade), style = MaterialTheme.typography.bodyLarge)
            TextButton(
                onClick = { estado.fluxo = estado.fluxo.abrirDivulgacao() },
                colors = ButtonDefaults.textButtonColors(contentColor = cores.onWarningContainer),
            ) { Text(stringResource(Res.string.resolver)) }
        }
        fimPausa != null -> Cartao(esquema.tertiaryContainer, esquema.onTertiaryContainer) {
            Icon(painterResource(Res.drawable.ic_pause_circle), null, Modifier.size(32.dp))
            val hora = horaTexto(dataLocal(fimPausa, painel.offsetFusoMin).minuto, sistema.hora24)
            Titulo(stringResource(Res.string.pausado_volta, hora))
            OutlinedButton(
                onClick = aoRetomar,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = esquema.onTertiaryContainer),
            ) { Text(stringResource(Res.string.retomar_agora)) }
        }
        else -> Column(
            Modifier.fillMaxWidth().gradientePrincipal(MaterialTheme.shapes.large).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(painterResource(Res.drawable.ic_shield_fill), null, Modifier.size(32.dp), Color.White)
            Text(
                stringResource(
                    if (geral == EstadoGeral.PROTEGIDO) Res.string.protecao_ativa else Res.string.protegido_parcial,
                ),
                Modifier.semantics { heading() },
                Color.White,
                style = MaterialTheme.typography.headlineSmall,
            )
            val protegeSites = (painel.config.metodoSites == MetodoSites.DNS_PRIVADO && painel.dns == EstadoDns.VERIFICADO) ||
                (painel.config.metodoSites == MetodoSites.VPN_LOCAL && painel.vpnAtiva && !painel.conflitoDns)
            val sufixoSites = when {
                !protegeSites -> ""
                painel.config.metodoSites == MetodoSites.VPN_LOCAL -> " · ${stringResource(Res.string.sites_protegidos_vpn)}"
                else -> " · ${stringResource(Res.string.sites_protegidos_dns)}"
            }
            Text(
                textoItens(painel.config) + sufixoSites,
                color = Color.White,
                style = MaterialTheme.typography.bodyLarge,
            )
            OutlinedButton(
                onClick = aoPausar,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                border = BorderStroke(1.dp, Color.White),
            ) { Text(stringResource(Res.string.pausar)) }
        }
    }
}

@Composable
private fun textoItens(config: ConfigBloqueio): String {
    val itens = contarItens(config.recursos)
    return if (itens == 1) stringResource(Res.string.itens_um) else stringResource(Res.string.itens_varios, itens)
}

@Composable
internal fun Cartao(fundo: Color, conteudoCor: Color, conteudo: @Composable ColumnScope.() -> Unit) {
    Surface(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large, color = fundo, contentColor = conteudoCor) {
        Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp), content = conteudo)
    }
}

@Composable
internal fun Titulo(texto: String) {
    Text(texto, Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineSmall)
}

/** O que está bloqueado, quando e o estado agora (RN-20, RN-28). */
@Composable
private fun CartaoBloqueio(sistema: Sistema, painel: Painel, aoEditar: () -> Unit) {
    val config = painel.config
    val cores = LocalCores.current
    val h24 = sistema.hora24
    val nomes = itensDoResumo(config.recursos).map { recurso ->
        stringResource(
            when (recurso) {
                Recurso.YT_SHORTS -> Res.string.chave_shorts
                Recurso.YT_APP -> Res.string.alvo_yt_app
                Recurso.IG_REELS -> Res.string.chave_reels
                Recurso.IG_EXPLORAR -> Res.string.chave_explorar
                Recurso.IG_PARA_VOCE -> Res.string.chave_para_voce
                Recurso.IG_APP -> Res.string.alvo_ig_app
                Recurso.TIKTOK_APP -> Res.string.alvo_tiktok_app
            },
        )
    }.joinToString()
    val local = dataLocal(painel.agoraEpochMs, painel.offsetFusoMin)
    val usados = (consumoHoje(painel.tempo, local.dia) / MINUTO_MS).toInt()
    // RN-62: sem Acessibilidade o bloqueio de apps está inativo.
    val ativo = Problema.Acessibilidade !in painel.problemas &&
        vigente(config, painel.tempo, painel.temSenha, painel.agoraEpochMs, painel.offsetFusoMin)

    Grupo {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(nomes, style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(painterResource(iconeDoModo(config.modo)), null, Modifier.size(20.dp))
                Text(
                    if (config.modo == Modo.LIMITE_DIARIO) {
                        stringResource(Res.string.minutos, config.limiteMin)
                    } else {
                        stringResource(nomeDoModo(config.modo))
                    },
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            val inativoAte = if (ativo || config.modo != Modo.HORARIOS || Problema.Acessibilidade in painel.problemas ||
                pausaAtiva(painel.tempo)
            ) {
                null
            } else {
                proximaMudanca(config.faixas, painel.agoraEpochMs, painel.offsetFusoMin)
            }
            val estado = when {
                ativo -> stringResource(Res.string.ativo_agora)
                inativoAte != null -> {
                    val hora = horaTexto(inativoAte.minuto, h24)
                    // A mais de um dia, só a hora enganaria.
                    val longe = (inativoAte.dia - local.dia) * DIA_MS +
                        (inativoAte.minuto - local.minuto) * MINUTO_MS >= DIA_MS
                    val dias = stringResource(Res.string.dias_nomes).split(",")
                    stringResource(
                        Res.string.inativo_ate,
                        if (longe) "${dias[inativoAte.diaSemana.ordinal]} $hora" else hora,
                    )
                }
                config.modo == Modo.LIMITE_DIARIO && local.diaSemana !in config.diasLimite ->
                    stringResource(Res.string.inativo_hoje)
                else -> stringResource(Res.string.inativo)
            }
            Text(
                estado,
                color = if (ativo) cores.success else MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
            if (config.modo == Modo.LIMITE_DIARIO && local.diaSemana in config.diasLimite) {
                Text(
                    if (usados >= config.limiteMin) {
                        stringResource(Res.string.limite_atingido)
                    } else {
                        stringResource(Res.string.usados_hoje, usados, config.limiteMin)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                )
                BarraConsumo(usados, config.limiteMin)
            }
            TextButton(onClick = aoEditar, modifier = Modifier.align(Alignment.End)) {
                Icon(painterResource(Res.drawable.ic_edit), null, Modifier.size(20.dp))
                Text(stringResource(Res.string.editar), Modifier.padding(start = 8.dp))
            }
        }
    }
}

/** DESIGN 5.5. [restantes] nulo é sem limite. */
@Composable
private fun FolhaPausa(restantes: Map<Int, Int>?, desligadas: Boolean, aoPausar: (Int) -> Unit) {
    fun livre(opcao: Int) = restantes == null || (restantes[opcao] ?: 0) > 0
    var escolhida by rememberSaveable { mutableIntStateOf(15) }
    // A preferida é 15; esgotada, a primeira com pausa restante.
    val minutos = if (livre(escolhida)) escolhida else DURACOES_PAUSA_MIN.firstOrNull(::livre) ?: escolhida
    val alguma = DURACOES_PAUSA_MIN.any(::livre)
    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Titulo(stringResource(Res.string.pausa_titulo))
        Text(stringResource(Res.string.pausa_pergunta), style = MaterialTheme.typography.bodyLarge)
        val empilhar = LocalDensity.current.fontScale > 1.3f
        Grupo {
            Column(Modifier.selectableGroup()) {
                DURACOES_PAUSA_MIN.forEachIndexed { indice, opcao ->
                    if (indice > 0) Divisor()
                    val habilitada = livre(opcao)
                    val selecionada = opcao == minutos && habilitada
                    val textoSaldo = if (restantes == null) {
                        stringResource(Res.string.sem_limite)
                    } else {
                        stringResource(Res.string.pausa_restam_qtd, restantes[opcao] ?: 0)
                    }
                    val corTexto = if (habilitada) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    Row(
                        Modifier.fillMaxWidth()
                            .selectable(selected = selecionada, enabled = habilitada, role = Role.RadioButton) {
                                escolhida = opcao
                            }
                            .heightIn(min = 56.dp)
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        RadioButton(selected = selecionada, onClick = null, enabled = habilitada)
                        if (empilhar) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    stringResource(Res.string.minutos, opcao),
                                    color = corTexto,
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                Text(
                                    textoSaldo,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                )
                            }
                        } else {
                            Text(
                                stringResource(Res.string.minutos, opcao),
                                Modifier.weight(1f),
                                color = corTexto,
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                textoSaldo,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                            )
                        }
                    }
                }
            }
        }
        Text(
            stringResource(
                when {
                    alguma -> Res.string.pausa_explica
                    desligadas -> Res.string.pausas_desligadas_folha
                    else -> Res.string.pausas_esgotadas
                },
            ),
            style = MaterialTheme.typography.bodyMedium,
        )
        BotaoGradiente(
            stringResource(Res.string.pausar_minutos, minutos),
            { aoPausar(minutos) },
            Modifier.fillMaxWidth(),
            habilitado = livre(minutos),
        )
    }
}

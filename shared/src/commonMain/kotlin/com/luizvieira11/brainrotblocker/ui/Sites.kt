package com.luizvieira11.brainrotblocker.ui

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import brainrotblocker.shared.generated.resources.*
import com.luizvieira11.brainrotblocker.regras.ConfigBloqueio
import com.luizvieira11.brainrotblocker.regras.MetodoSites
import com.luizvieira11.brainrotblocker.sites.EstadoDns
import com.luizvieira11.brainrotblocker.sites.PROVEDORES
import com.luizvieira11.brainrotblocker.sites.dnsEstritoConflitaComVpn
import com.luizvieira11.brainrotblocker.sites.estadoDnsPrivado
import com.luizvieira11.brainrotblocker.sites.observarDns
import com.luizvieira11.brainrotblocker.sites.provedor
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** RN-52: a rede padrão agora, contra o provedor da config. */
internal fun dnsAtual(sistema: Sistema, config: ConfigBloqueio): EstadoDns {
    val leitura = sistema.dnsPrivado()
    return estadoDnsPrivado(leitura.ativo, leitura.nome, provedor(config.provedorId).hostname, leitura.temRede)
}

private fun nomeDoProvedor(id: String): Pair<StringResource, StringResource> = when (id) {
    "cleanbrowsing-family" -> Res.string.prov_cleanbrowsing_family_nome to Res.string.prov_cleanbrowsing_family
    "cloudflare-families" -> Res.string.prov_cloudflare_families_nome to Res.string.prov_cloudflare_families
    "adguard-family" -> Res.string.prov_adguard_family_nome to Res.string.prov_adguard_family
    else -> Res.string.prov_cleanbrowsing_adult_nome to Res.string.prov_cleanbrowsing_adult
}

/** DESIGN 5.6: a escolha do método. A VPN entra na Etapa 10. */
@Composable
fun Sites(sistema: Sistema, estado: EstadoApp, aoVoltar: () -> Unit) {
    val salva = remember { sistema.lerConfig() ?: ConfigBloqueio(emptySet()) }
    var metodo by rememberSaveable { mutableStateOf(salva.metodoSites) }
    var provedorId by rememberSaveable { mutableStateOf(salva.provedorId) }

    Estrutura(stringResource(Res.string.sites_titulo), aoVoltar) {
        Text(
            stringResource(Res.string.sites_pergunta),
            Modifier.semantics { heading() },
            style = MaterialTheme.typography.headlineMedium,
        )
        Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            CartaoOpcao(
                metodo == MetodoSites.DNS_PRIVADO,
                Res.drawable.ic_dns,
                stringResource(Res.string.dns_privado),
                { metodo = MetodoSites.DNS_PRIVADO },
                selo = stringResource(Res.string.recomendado),
            ) {
                Text(stringResource(Res.string.dns_apoio), style = MaterialTheme.typography.bodyMedium)
                Ponto(true, Res.string.dns_mais)
                Ponto(false, Res.string.dns_menos_configura)
                Ponto(false, Res.string.dns_menos_desligar)
                Ponto(false, Res.string.dns_menos_navegador)
            }
            CartaoOpcao(
                metodo == MetodoSites.VPN_LOCAL,
                Res.drawable.ic_vpn_lock,
                stringResource(Res.string.vpn_titulo),
                { metodo = MetodoSites.VPN_LOCAL },
            ) {
                Text(stringResource(Res.string.vpn_descricao), style = MaterialTheme.typography.bodyMedium)
                Ponto(true, Res.string.vpn_mais_toque)
                Ponto(false, Res.string.vpn_menos_vaga)
                Ponto(false, Res.string.vpn_menos_bateria)
                Ponto(false, Res.string.vpn_menos_fora)
                Ponto(false, Res.string.dns_menos_navegador)
            }
            CartaoOpcao(
                metodo == MetodoSites.NENHUM,
                Res.drawable.ic_public_off,
                stringResource(Res.string.sites_desligado),
                { metodo = MetodoSites.NENHUM },
            )
        }
        if (metodo == MetodoSites.DNS_PRIVADO || metodo == MetodoSites.VPN_LOCAL) {
            Text(
                stringResource(Res.string.provedor),
                Modifier.semantics { heading() },
                style = MaterialTheme.typography.titleSmall,
            )
            Grupo {
                Column(Modifier.selectableGroup()) {
                    PROVEDORES.forEachIndexed { indice, opcao ->
                        if (indice > 0) Divisor()
                        val (nome, apoio) = nomeDoProvedor(opcao.id)
                        val escolhido = opcao.id == provedorId
                        Row(
                            Modifier.fillMaxWidth()
                                .selectable(escolhido, role = Role.RadioButton) { provedorId = opcao.id }
                                .heightIn(min = 72.dp).padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            RadioButton(escolhido, onClick = null)
                            Column(Modifier.weight(1f)) {
                                Text(stringResource(nome), style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    stringResource(apoio),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                        }
                    }
                }
            }
        }
        BotaoGradiente(
            stringResource(Res.string.continuar),
            { estado.salvarSites(sistema, metodo, provedorId) },
            Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun Ponto(favor: Boolean, texto: StringResource) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(
            painterResource(if (favor) Res.drawable.ic_check else Res.drawable.ic_remove),
            null,
            Modifier.padding(top = 2.dp).size(16.dp),
            MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(stringResource(texto), style = MaterialTheme.typography.bodyMedium)
    }
}

/** DESIGN 5.6 "DNS privado guiado": o app não muda o valor nem abre a tela dele. */
@Composable
fun GuiaDns(sistema: Sistema, estado: EstadoApp, aoVoltar: () -> Unit) {
    val config = remember { sistema.lerConfig() ?: ConfigBloqueio(emptySet()) }
    val provedorId = estado.dnsEmConfiguracao ?: config.provedorId
    val hostname = provedor(provedorId).hostname
    var resultado by rememberSaveable { mutableStateOf<EstadoDns?>(null) }
    var copiado by rememberSaveable { mutableStateOf(false) }

    fun verificar() {
        val leitura = sistema.dnsPrivado()
        val dns = estadoDnsPrivado(leitura.ativo, leitura.nome, hostname, leitura.temRede)
        if (dns == EstadoDns.VERIFICADO) {
            estado.confirmarDnsVerificado(sistema)
        }
        resultado = dns
    }

    Estrutura(stringResource(Res.string.dns_guia_titulo), {
        estado.cancelarDnsEmConfiguracao()
        aoVoltar()
    }) {
        Text(stringResource(Res.string.dns_passo_copiar), style = MaterialTheme.typography.bodyLarge)
        Grupo {
            Row(Modifier.padding(start = 16.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(hostname, Modifier.weight(1f).padding(vertical = 12.dp), style = MaterialTheme.typography.titleMedium)
                IconButton(
                    onClick = {
                        sistema.copiar(hostname)
                        copiado = true
                    },
                ) { Icon(painterResource(Res.drawable.ic_content_copy), stringResource(Res.string.copiar_endereco)) }
            }
        }
        // Do 13 em diante o sistema já avisa que copiou.
        if (copiado && !sistema.android13) {
            Text(
                stringResource(Res.string.copiado),
                Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        Text(stringResource(Res.string.dns_passo_abrir), style = MaterialTheme.typography.bodyLarge)
        Text(stringResource(Res.string.dns_passo_colar), style = MaterialTheme.typography.bodyLarge)
        Text(
            stringResource(Res.string.dns_sempre),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
        )
        OutlinedButton(onClick = { sistema.abrirRede() }, Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
            Text(stringResource(Res.string.abrir_configuracoes))
        }
        BotaoGradiente(stringResource(Res.string.verificar_dns), ::verificar, Modifier.fillMaxWidth())
        resultado?.let { dns ->
            val certo = dns == EstadoDns.VERIFICADO
            val cor = if (certo) LocalCores.current.success else MaterialTheme.colorScheme.error
            Row(
                Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(painterResource(if (certo) Res.drawable.ic_check_circle else Res.drawable.ic_warning), null, tint = cor)
                Text(
                    when (dns) {
                        EstadoDns.VERIFICADO -> stringResource(Res.string.dns_verificado)
                        EstadoDns.OUTRO_HOST -> stringResource(Res.string.dns_outro_host, hostname)
                        EstadoDns.AUTOMATICO -> stringResource(Res.string.dns_automatico)
                        EstadoDns.DESLIGADO -> stringResource(Res.string.dns_desligado)
                        EstadoDns.SEM_REDE -> stringResource(Res.string.dns_sem_rede)
                    },
                    color = cor,
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        }
        OutlinedButton(
            onClick = { estado.fluxo = estado.fluxo.avancar() },
            Modifier.fillMaxWidth().heightIn(min = 56.dp),
            enabled = resultado == EstadoDns.VERIFICADO,
        ) { Text(stringResource(Res.string.continuar)) }
    }
}

/** DESIGN 5.6: divulgação da VPN local no mesmo formato da O3. */
@Composable
fun DivulgacaoVpn(sistema: Sistema, estado: EstadoApp, aoVoltar: () -> Unit) {
    val rolagem = rememberScrollState()
    var leu by remember { mutableStateOf(false) }
    var recusadaSistema by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(rolagem.value, rolagem.maxValue) {
        if (rolagem.maxValue != Int.MAX_VALUE && rolagem.value >= rolagem.maxValue) leu = true
    }
    Scaffold(
        topBar = { BarraSuperior(stringResource(Res.string.vpn_titulo), aoVoltar) },
        bottomBar = {
            val recusar: @Composable (Modifier) -> Unit = { modifier ->
                OutlinedButton(
                    onClick = aoVoltar,
                    modifier = modifier.heightIn(min = 56.dp),
                ) { Text(stringResource(Res.string.vpn_divulgacao_recusar), textAlign = TextAlign.Center) }
            }
            val aceitar: @Composable (Modifier) -> Unit = { modifier ->
                BotaoGradiente(
                    stringResource(Res.string.vpn_divulgacao_aceitar),
                    {
                        estado.religarVpn(sistema) { aceitou ->
                            if (aceitou) aoVoltar() else recusadaSistema = true
                        }
                    },
                    modifier,
                    habilitado = leu,
                )
            }
            Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                val margem = Modifier.windowInsetsPadding(WindowInsets.navigationBars).padding(12.dp)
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
                painterResource(Res.drawable.ic_vpn_lock),
                stringResource(Res.string.vpn_titulo),
                Modifier.size(48.dp),
                MaterialTheme.colorScheme.primary,
            )
            Text(
                stringResource(Res.string.vpn_divulgacao_titulo),
                Modifier.semantics { heading() },
                style = MaterialTheme.typography.headlineSmall,
            )
            Text(stringResource(Res.string.vpn_divulgacao_corpo), style = MaterialTheme.typography.bodyLarge)
            if (recusadaSistema) {
                Text(
                    stringResource(Res.string.vpn_permissao_recusada),
                    Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyLarge,
                )
                OutlinedButton(
                    onClick = { estado.fluxo = estado.fluxo.voltar()?.voltar() ?: estado.fluxo },
                    Modifier.fillMaxWidth().heightIn(min = 56.dp),
                ) { Text(stringResource(Res.string.vpn_escolher_dns)) }
            }
        }
    }
}

/** DESIGN 5.6: controle da VPN local, conflitos e lista pessoal. */
@Composable
fun TelaVpn(sistema: Sistema, estado: EstadoApp, aoVoltar: () -> Unit) {
    var tique by remember { mutableIntStateOf(0) }
    val dono = LocalLifecycleOwner.current
    LaunchedEffect(dono) {
        dono.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                tique++
                delay(500)
            }
        }
    }
    val ativa = remember(tique) { sistema.vpnAtiva() }
    val outraVpn = remember(tique) { sistema.outraVpnAtiva() }
    val conflitoDns = remember(tique) { dnsEstritoConflitaComVpn(sistema.dnsPrivado()) }
    val lista = remember(tique) { sistema.lerConfig()?.listaPessoal.orEmpty() }
    var entrada by rememberSaveable { mutableStateOf("") }
    var erroDominio by rememberSaveable { mutableStateOf(false) }

    fun adicionar() {
        if (estado.adicionarSitePessoal(sistema, entrada)) {
            entrada = ""
            erroDominio = false
            tique++
        } else {
            erroDominio = true
        }
    }

    Estrutura(stringResource(Res.string.vpn_titulo), aoVoltar) {
        if (ativa) {
            Row(
                Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    painterResource(Res.drawable.ic_check_circle),
                    null,
                    tint = LocalCores.current.success,
                )
                Text(
                    stringResource(Res.string.vpn_ativa),
                    color = LocalCores.current.success,
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        } else {
            Cartao(LocalCores.current.warningContainer, LocalCores.current.onWarningContainer) {
                Icon(painterResource(Res.drawable.ic_vpn_lock), null, Modifier.size(32.dp))
                Titulo(stringResource(Res.string.vpn_inativa))
                Text(stringResource(Res.string.vpn_passo_ligar_texto), style = MaterialTheme.typography.bodyMedium)
            }
        }

        if (outraVpn) {
            Text(
                stringResource(Res.string.vpn_outra_ativa),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
            )
            OutlinedButton(
                onClick = aoVoltar,
                Modifier.fillMaxWidth().heightIn(min = 56.dp),
            ) { Text(stringResource(Res.string.vpn_escolher_dns)) }
        }

        if (conflitoDns) {
            Cartao(LocalCores.current.warningContainer, LocalCores.current.onWarningContainer) {
                Icon(painterResource(Res.drawable.ic_dns), null, Modifier.size(28.dp))
                Titulo(stringResource(Res.string.vpn_conflito_dns_inicio_titulo))
                Text(stringResource(Res.string.vpn_conflito_dns_inicio_texto), style = MaterialTheme.typography.bodyMedium)
                OutlinedButton(
                    onClick = { sistema.abrirRede() },
                    Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) { Text(stringResource(Res.string.abrir_configuracoes)) }
            }
        }

        if (!ativa) {
            BotaoGradiente(
                stringResource(Res.string.vpn_ligar),
                { estado.fluxo = estado.fluxo.abrirDivulgacaoVpn() },
                Modifier.fillMaxWidth(),
                habilitado = !outraVpn,
            )
            return@Estrutura
        }

        OutlinedButton(
            onClick = {
                estado.desligarVpnPeloApp(sistema)
                tique++
            },
            Modifier.fillMaxWidth().heightIn(min = 56.dp),
        ) { Text(stringResource(Res.string.vpn_desligar)) }

        Text(
            stringResource(Res.string.vpn_sempre),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
        )

        Text(
            stringResource(Res.string.vpn_sempre_ativa_titulo),
            Modifier.semantics { heading() },
            style = MaterialTheme.typography.titleSmall,
        )
        Grupo {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(Res.string.vpn_sempre_ativa_texto), style = MaterialTheme.typography.bodyMedium)
                OutlinedButton(
                    onClick = { sistema.abrirVpnSistema() },
                    Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) { Text(stringResource(Res.string.vpn_abrir_sistema)) }
            }
        }

        Text(
            stringResource(Res.string.lista_pessoal_titulo),
            Modifier.semantics { heading() },
            style = MaterialTheme.typography.titleSmall,
        )
        val campoDominio: @Composable (Modifier) -> Unit = { modifier ->
            OutlinedTextField(
                value = entrada,
                onValueChange = {
                    entrada = it
                    erroDominio = false
                },
                modifier = modifier,
                label = { Text(stringResource(Res.string.lista_pessoal_dica)) },
                singleLine = true,
                isError = erroDominio,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { adicionar() }),
            )
        }
        val botaoAdicionar: @Composable (Modifier) -> Unit = { modifier ->
            OutlinedButton(
                onClick = ::adicionar,
                modifier = modifier.heightIn(min = 56.dp),
            ) { Text(stringResource(Res.string.lista_pessoal_adicionar)) }
        }
        if (LocalDensity.current.fontScale > 1.3f) {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                campoDominio(Modifier.fillMaxWidth())
                botaoAdicionar(Modifier.fillMaxWidth())
            }
        } else {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                campoDominio(Modifier.weight(1f))
                botaoAdicionar(Modifier)
            }
        }
        if (erroDominio) {
            Text(
                stringResource(Res.string.lista_pessoal_invalido),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
            )
        }

        if (lista.isEmpty()) {
            Text(
                stringResource(Res.string.lista_pessoal_vazia),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
        } else {
            Grupo {
                lista.forEachIndexed { indice, dominio ->
                    if (indice > 0) Divisor()
                    Row(
                        Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(dominio, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                        IconButton(
                            onClick = {
                                estado.removerSitePessoal(sistema, dominio)
                                tique++
                            },
                        ) {
                            Icon(
                                painterResource(Res.drawable.ic_delete),
                                stringResource(Res.string.lista_pessoal_remover, dominio),
                            )
                        }
                    }
                }
            }
        }

        OutlinedButton(
            onClick = { estado.fluxo = estado.fluxo.avancar() },
            Modifier.fillMaxWidth().heightIn(min = 56.dp),
        ) { Text(stringResource(Res.string.continuar)) }
    }
}

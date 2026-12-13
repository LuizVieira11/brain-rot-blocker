package com.luizvieira11.brainrotblocker.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import brainrotblocker.shared.generated.resources.*
import com.luizvieira11.brainrotblocker.deteccao.AppAlvo
import com.luizvieira11.brainrotblocker.regras.Recurso
import com.luizvieira11.brainrotblocker.regras.alternar
import com.luizvieira11.brainrotblocker.regras.chaveVisivel
import com.luizvieira11.brainrotblocker.regras.contarItens
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** DESIGN 5.3. */
@Composable
fun OQueBloquear(sistema: Sistema, estado: EstadoApp, aoVoltar: () -> Unit) {
    val permissoes = permissoesAtuais(sistema)
    val config = estado.rascunho
    val instalados = AppAlvo.entries.filter { sistema.versaoInstalada(it) != null }
    var outrosAbertos by rememberSaveable { mutableStateOf(false) }
    val itens = contarItens(config.recursos)

    Estrutura(
        stringResource(Res.string.bloqueio),
        aoVoltar,
        rodape = {
            RodapeAcao(
                when (itens) {
                    0 -> stringResource(Res.string.escolha_um_item)
                    1 -> stringResource(Res.string.itens_um)
                    else -> stringResource(Res.string.itens_varios, itens)
                },
                stringResource(Res.string.quando_bloquear),
                { estado.fluxo = estado.fluxo.avancar() },
                habilitado = itens > 0,
                icone = Res.drawable.ic_arrow_forward,
            )
        },
    ) {
        BarraPassos(1)
        Text(
            stringResource(Res.string.o_que),
            Modifier.semantics { heading() },
            style = MaterialTheme.typography.headlineMedium,
        )
        if (!permissoes.acessibilidade) AvisoAcessibilidade { estado.fluxo = estado.fluxo.abrirDivulgacao() }
        if (estado.fluxo.primeiroUso && !estado.avisoInfoFechado) {
            Surface(
                Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.secondaryContainer,
            ) {
                Row(
                    Modifier.padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(painterResource(Res.drawable.ic_apps), null)
                    Text(
                        stringResource(Res.string.ja_marcados),
                        Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    IconButton(onClick = { estado.avisoInfoFechado = true }) {
                        Icon(painterResource(Res.drawable.ic_close), stringResource(Res.string.fechar))
                    }
                }
            }
        }

        val cartao: @Composable (AppAlvo) -> Unit = { app ->
            CartaoDoApp(app, app in instalados, !permissoes.acessibilidade, estado)
        }
        if (instalados.isEmpty()) {
            Text(stringResource(Res.string.nenhum_instalado), style = MaterialTheme.typography.bodyLarge)
            AppAlvo.entries.forEach { cartao(it) }
        } else {
            instalados.forEach { cartao(it) }
            val outros = AppAlvo.entries - instalados.toSet()
            if (outros.isNotEmpty()) {
                Row(
                    Modifier.fillMaxWidth().clickable(role = Role.Button) { outrosAbertos = !outrosAbertos }
                        .heightIn(min = 56.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        stringResource(Res.string.outros_apps),
                        Modifier.weight(1f),
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Icon(
                        painterResource(Res.drawable.ic_chevron_right),
                        null,
                        Modifier.rotate(if (outrosAbertos) 90f else 0f),
                    )
                }
                if (outrosAbertos) outros.forEach { cartao(it) }
            }
        }
    }
}

@Composable
private fun CartaoDoApp(app: AppAlvo, instalado: Boolean, semAcessibilidade: Boolean, estado: EstadoApp) {
    val config = estado.rascunho
    val inteiro = app.appInteiro in config.recursos
    CartaoApp(
        stringResource(
            when (app) {
                AppAlvo.YOUTUBE -> Res.string.alvo_yt_app
                AppAlvo.INSTAGRAM -> Res.string.alvo_ig_app
                AppAlvo.TIKTOK -> Res.string.alvo_tiktok_app
            },
        ),
        when (app) {
            AppAlvo.YOUTUBE -> Res.drawable.ic_smart_display
            AppAlvo.INSTAGRAM -> Res.drawable.ic_photo_camera
            AppAlvo.TIKTOK -> Res.drawable.ic_music_note
        },
        instalado,
        semAcessibilidade,
        rodape = when {
            app == AppAlvo.TIKTOK -> stringResource(Res.string.liberado_tiktok)
            inteiro -> ""
            app == AppAlvo.YOUTUBE -> stringResource(Res.string.liberado_youtube)
            else -> stringResource(Res.string.liberado_instagram)
        },
    ) {
        app.recursos.forEachIndexed { indice, recurso ->
            if (indice > 0) Divisor()
            val chave = chaveVisivel(config.recursos, recurso)
            LinhaChave(
                stringResource(
                    when (recurso) {
                        Recurso.YT_SHORTS -> Res.string.chave_shorts
                        Recurso.IG_REELS -> Res.string.chave_reels
                        Recurso.IG_EXPLORAR -> Res.string.chave_explorar
                        Recurso.IG_PARA_VOCE -> Res.string.chave_para_voce
                        Recurso.YT_APP, Recurso.IG_APP, Recurso.TIKTOK_APP -> Res.string.app_inteiro
                    },
                ),
                chave.ligada,
                { estado.mudar(estado.rascunho.alternar(recurso)) },
                habilitada = chave.habilitada,
                apoio = if (chave.habilitada) null else stringResource(Res.string.incluido_inteiro),
            )
            if (recurso == Recurso.IG_EXPLORAR && chave.habilitada && chave.ligada) {
                SeletorExplorar(config.modoExplorar) { estado.mudar(estado.rascunho.copy(modoExplorar = it)) }
            }
        }
    }
}

/** DESIGN 4.10, variante da Acessibilidade. */
@Composable
fun AvisoAcessibilidade(aoReativar: () -> Unit) {
    Aviso(
        Res.drawable.ic_accessibility_new,
        stringResource(Res.string.aviso_acessibilidade),
        stringResource(Res.string.reativar),
        aoReativar,
        texto = stringResource(Res.string.aviso_acessibilidade_texto),
    )
}

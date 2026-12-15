package com.luizvieira11.brainrotblocker.ui

import com.luizvieira11.brainrotblocker.deteccao.AppAlvo
import com.luizvieira11.brainrotblocker.deteccao.Saude
import com.luizvieira11.brainrotblocker.regras.ConfigBloqueio
import com.luizvieira11.brainrotblocker.regras.CotaPausas
import com.luizvieira11.brainrotblocker.regras.EstadoSenha
import com.luizvieira11.brainrotblocker.regras.EstadoTempo
import com.luizvieira11.brainrotblocker.regras.MetodoSites
import com.luizvieira11.brainrotblocker.sites.EstadoSites
import com.luizvieira11.brainrotblocker.sites.LeituraDns
import com.luizvieira11.brainrotblocker.sites.PROVEDOR_PADRAO
import com.luizvieira11.brainrotblocker.regras.Evento
import com.luizvieira11.brainrotblocker.regras.Operacao
import com.luizvieira11.brainrotblocker.regras.Recurso
import com.luizvieira11.brainrotblocker.regras.Tema
import com.luizvieira11.brainrotblocker.regras.TextoPausa
import com.luizvieira11.brainrotblocker.regras.TipoEvento
import com.luizvieira11.brainrotblocker.regras.alternar
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

private class SistemaFalso(var senha: EstadoSenha) : Sistema {
    var config: ConfigBloqueio? = ConfigBloqueio(setOf(Recurso.YT_SHORTS))
    var adminDesativado = false
    var ativo = false
    var sites = EstadoSites()

    override fun dnsPrivado() = LeituraDns(ativo = false, nome = null, temRede = true)
    override fun abrirRede() = true
    override fun copiar(texto: String) = Unit
    override fun lerSites() = sites
    override fun salvarSites(sites: EstadoSites) {
        this.sites = sites
    }
    override fun vpnAtiva() = false
    override fun outraVpnAtiva() = false
    override fun ligarVpn(aoResultado: (Boolean) -> Unit) = aoResultado(false)
    override fun desligarVpn() = Unit
    override fun abrirVpnSistema() = true

    override fun lerSenha() = senha
    override fun salvarSenha(senha: EstadoSenha) {
        this.senha = senha
    }
    override fun lerConfig() = config
    override fun salvarConfig(config: ConfigBloqueio) {
        this.config = config
    }
    override fun tempoAtual() = EstadoTempo(tma = 1_000)
    override fun desativarAdmin() {
        adminDesativado = true
    }
    override fun versaoInstalada(app: AppAlvo): Long? = null

    override val android13 = false
    override val versaoApp = ""
    override val hora24 = true
    override fun permissoes() = Permissoes(true, true, true)
    override fun abrirAcessibilidade() = true
    override fun abrirBateria() = Unit
    override fun pedirNotificacoes() = Unit
    override fun abrirIdioma() = Unit
    override fun lerTema() = Tema.SISTEMA
    override fun salvarTema(tema: Tema) = Unit
    override fun lerSaude() = emptyMap<AppAlvo, Saude>()
    override fun salvarTempo(tempo: EstadoTempo) = Unit
    override fun agoraEpochMs() = 0L
    override fun offsetFusoMin(epochMs: Long) = 0
    override fun mostrarPausa(textos: TextoPausa, fimEpochMs: Long) = Unit
    override fun cancelarPausa() = Unit
    override fun ajustarBarras(topoEscuro: Boolean, baixoEscuro: Boolean) = Unit
    override suspend fun criarSenha(senha: String) = EstadoSenha()
    override suspend fun confereSenha(senha: String, estado: EstadoSenha) = false
    override fun lerHistorico() = emptyList<Evento>()
    override fun registrar(tipo: TipoEvento) = Unit
    override fun adminAtivo() = ativo
    override fun ativarAdmin() = Unit
    override fun dataHora(epochMs: Long) = ""
}

class EstadoAppSenhaTest {

    private val sistema = SistemaFalso(EstadoSenha(hash = "h", sal = "s"))
    private val estado = EstadoApp(primeiroUso = false)

    private fun editar(recurso: Recurso) {
        estado.comecarEdicao(sistema)
        estado.fluxo = estado.fluxo.avancar()
        estado.mudar(estado.rascunho.alternar(recurso))
        estado.salvar(sistema)
    }

    @Test
    fun `RN-41 salvar ligando uma chave nao pede senha`() {
        editar(Recurso.IG_REELS)
        assertEquals(Pagina.INICIO, estado.fluxo.pagina)
        assertEquals(setOf(Recurso.YT_SHORTS, Recurso.IG_REELS), sistema.config?.recursos)
    }

    @Test
    fun `RN-41 salvar desligando uma chave so grava depois da senha`() {
        editar(Recurso.YT_SHORTS)
        assertEquals(Pagina.PEDIR_SENHA, estado.fluxo.pagina)
        assertEquals(Operacao.SALVAR_BLOQUEIO, estado.pendente)
        assertEquals(setOf(Recurso.YT_SHORTS), sistema.config?.recursos)

        estado.concluirPedido(sistema, 1_000)
        assertEquals(emptySet(), sistema.config?.recursos)
        assertEquals(Pagina.INICIO, estado.fluxo.pagina)
        assertNull(estado.pendente)
    }

    @Test
    fun `RN-27 RN-41 pausar executa direto sem pedir senha mesmo com senha definida`() {
        var feito = 0
        estado.pedir(Operacao.PAUSAR, sistema) { feito++ }
        assertEquals(1, feito)
        assertEquals(Pagina.INICIO, estado.fluxo.pagina)
        assertNull(estado.pendente)
    }

    @Test
    fun `RN-42 sessao liberada executa direto e expira ao sair do app`() {
        var feito = 0
        estado.pedir(Operacao.DESLIGAR_ADMIN, sistema) { feito++ }
        assertEquals(0, feito)
        estado.concluirPedido(sistema, 1_000)
        assertTrue(sistema.adminDesativado)
        estado.pedir(Operacao.SALVAR_BLOQUEIO, sistema) { feito++ }
        assertEquals(1, feito)
        estado.aoSairDoApp()
        estado.pedir(Operacao.SALVAR_BLOQUEIO, sistema) { feito++ }
        assertEquals(1, feito)
    }

    @Test
    fun `RN-41 RN-46 cada pedido segue para o seu destino`() {
        estado.fluxo = estado.fluxo.abrirAjustes()
        estado.pedir(Operacao.DESLIGAR_ADMIN, sistema) {}
        assertFalse(sistema.adminDesativado)
        estado.concluirPedido(sistema, 1_000)
        assertTrue(sistema.adminDesativado)
        assertEquals(Pagina.AJUSTES, estado.fluxo.pagina)

        listOf(Operacao.SENHA to Pagina.SENHA, Operacao.HISTORICO to Pagina.HISTORICO).forEach { (op, pagina) ->
            estado.aoSairDoApp()
            estado.fluxo = fluxoInicial(primeiroUso = false).abrirAjustes()
            estado.pedir(op, sistema) {}
            estado.concluirPedido(sistema, 1_000)
            assertEquals(pagina, estado.fluxo.pagina)
        }
    }

    @Test
    fun `RN-42 RN-46 sair do app no historico volta aos ajustes`() {
        estado.fluxo = estado.fluxo.abrirAjustes().abrirHistorico()
        estado.aoSairDoApp()
        assertEquals(Pagina.AJUSTES, estado.fluxo.pagina)
    }

    @Test
    fun `RN-45 desligar pela senha ja conta como desligado antes de o Android confirmar`() {
        sistema.ativo = true
        estado.fluxo = estado.fluxo.abrirAjustes()
        estado.pedir(Operacao.DESLIGAR_ADMIN, sistema) {}
        estado.concluirPedido(sistema, 1_000)
        assertTrue(sistema.adminDesativado)
        // A remocao e assincrona: o sistema falso, como o Android, ainda responde ativo.
        assertFalse(estado.adminLigado(sistema))
        sistema.ativo = false
        assertFalse(estado.adminLigado(sistema))
        // Religado depois, no app ou nas Configuracoes: volta a aparecer ligado.
        sistema.ativo = true
        assertTrue(estado.adminLigado(sistema))
    }

    @Test
    fun `RN-42 com a sessao liberada abrir a senha pede a senha de novo`() {
        estado.fluxo = estado.fluxo.abrirAjustes()
        estado.liberar(1_000)
        var feito = 0
        estado.pedir(Operacao.SENHA, sistema) { feito++ }
        assertEquals(0, feito)
        assertEquals(Pagina.PEDIR_SENHA, estado.fluxo.pagina)
    }

    @Test
    fun `RN-42 sair do app na tela da senha volta aos ajustes`() {
        estado.fluxo = estado.fluxo.abrirAjustes().abrirSenha()
        estado.aoSairDoApp()
        assertEquals(Pagina.AJUSTES, estado.fluxo.pagina)
    }

    @Test
    fun `RN-42 no primeiro uso sair do app nao fecha a criacao da senha`() {
        val primeiro = EstadoApp(primeiroUso = true)
        primeiro.fluxo = primeiro.fluxo.abrirSenha()
        primeiro.aoSairDoApp()
        assertEquals(Pagina.SENHA, primeiro.fluxo.pagina)
    }

    @Test
    fun `RN-27 RN-41 diminuir pausas grava sem pedir a senha`() {
        estado.fluxo = estado.fluxo.abrirAjustes()
        val menos = CotaPausas(mapOf(5 to 0, 15 to 1, 30 to 1))
        estado.salvarPausas(sistema, menos)
        assertEquals(menos, sistema.config?.pausas)
        assertEquals(Pagina.AJUSTES, estado.fluxo.pagina)
        assertNull(estado.pendente)
    }

    @Test
    fun `RN-27 RN-41 aumentar pausas so grava depois da senha`() {
        estado.fluxo = estado.fluxo.abrirAjustes()
        val mais = CotaPausas(mapOf(5 to 2, 15 to 1, 30 to 1))
        estado.salvarPausas(sistema, mais)
        assertEquals(CotaPausas(), sistema.config?.pausas)
        assertEquals(Pagina.PEDIR_SENHA, estado.fluxo.pagina)
        assertEquals(Operacao.PAUSAS, estado.pendente)
        assertEquals(mais, estado.pausasPendentes)

        estado.concluirPedido(sistema, 1_000)
        assertEquals(mais, sistema.config?.pausas)
        assertEquals(setOf(Recurso.YT_SHORTS), sistema.config?.recursos)
        assertEquals(Pagina.AJUSTES, estado.fluxo.pagina)
        assertNull(estado.pausasPendentes)
    }

    @Test
    fun `RN-27 cota invalida e ignorada`() {
        estado.fluxo = estado.fluxo.abrirAjustes()
        estado.salvarPausas(sistema, CotaPausas(mapOf(5 to 6, 15 to 1, 30 to 1)))
        assertEquals(CotaPausas(), sistema.config?.pausas)
        assertEquals(Pagina.AJUSTES, estado.fluxo.pagina)
    }
    @Test
    fun `RN-42 sair do app durante a conferencia nao libera a sessao nem abre a senha`() {
        estado.fluxo = estado.fluxo.abrirAjustes()
        estado.pedir(Operacao.SENHA, sistema) {}
        // Home com o PBKDF2 ainda rodando: o resultado chega depois.
        estado.aoSairDoApp()
        estado.concluirPedido(sistema, 1_000)
        assertEquals(Pagina.AJUSTES, estado.fluxo.pagina)
        assertNull(estado.liberadoAteTma)
        assertNull(estado.pendente)
    }

    @Test
    fun `RN-42 sair do app na tela esqueci mantem o pedido para a senha certa`() {
        estado.fluxo = estado.fluxo.abrirAjustes()
        estado.pedir(Operacao.SENHA, sistema) {}
        estado.fluxo = estado.fluxo.abrirEsqueci()
        estado.aoSairDoApp()
        estado.fluxo = requireNotNull(estado.fluxo.voltar())
        estado.concluirPedido(sistema, 1_000)
        assertEquals(Pagina.SENHA, estado.fluxo.pagina)
    }

    private val comDns = ConfigBloqueio(setOf(Recurso.YT_SHORTS), metodoSites = MetodoSites.DNS_PRIVADO)

    @Test
    fun `RN-41 RN-50 trocar o metodo com senha so grava depois da senha e zera o estado dos sites`() {
        sistema.config = comDns
        sistema.sites = EstadoSites(jaFuncionou = true)
        estado.fluxo = estado.fluxo.abrirAjustes().abrirSites()
        estado.salvarSites(sistema, MetodoSites.NENHUM, PROVEDOR_PADRAO)
        assertEquals(Pagina.PEDIR_SENHA, estado.fluxo.pagina)
        assertEquals(Operacao.SITES, estado.pendente)
        assertEquals(comDns, sistema.config)
        assertEquals(EstadoSites(jaFuncionou = true), sistema.sites)

        estado.concluirPedido(sistema, 1_000)
        assertEquals(MetodoSites.NENHUM, sistema.config?.metodoSites)
        assertEquals(EstadoSites(), sistema.sites)
        assertEquals(Pagina.AJUSTES, estado.fluxo.pagina)
        assertNull(estado.sitesPendentes)
    }

    @Test
    fun `RN-41 RN-52 ligar o DNS a partir de NENHUM abre o guia e so grava em confirmarDnsVerificado`() {
        estado.fluxo = estado.fluxo.abrirSites()
        estado.salvarSites(sistema, MetodoSites.DNS_PRIVADO, PROVEDOR_PADRAO)
        assertEquals(Pagina.DNS, estado.fluxo.pagina)
        assertEquals(MetodoSites.NENHUM, sistema.config?.metodoSites)
        assertEquals(PROVEDOR_PADRAO, estado.dnsEmConfiguracao)
        assertNull(estado.pendente)

        estado.confirmarDnsVerificado(sistema)
        assertEquals(comDns, sistema.config)
        assertTrue(sistema.sites.jaFuncionou)
        assertNull(estado.dnsEmConfiguracao)
    }

    @Test
    fun `RN-50 spec 4-1 voltar ao Quando e continuar preserva os sites e as pausas salvos`() {
        val estado = EstadoApp(primeiroUso = true)
        sistema.config = null
        estado.fluxo = Fluxo(Pagina.PRONTO, primeiroUso = true)
        estado.comecarEdicao(sistema)
        estado.fluxo = estado.fluxo.avancar()
        estado.salvar(sistema)
        estado.salvarSites(sistema, MetodoSites.DNS_PRIVADO, "cloudflare-families")
        estado.confirmarDnsVerificado(sistema)
        val pausas = CotaPausas(semLimite = true)
        sistema.config = sistema.config?.copy(pausas = pausas)

        estado.fluxo = estado.fluxo.voltar()!!.voltar()!!
        assertEquals(Pagina.QUANDO, estado.fluxo.pagina)
        estado.salvar(sistema)

        assertEquals(MetodoSites.DNS_PRIVADO, sistema.config?.metodoSites)
        assertEquals("cloudflare-families", sistema.config?.provedorId)
        assertEquals(pausas, sistema.config?.pausas)
    }

    @Test
    fun `RN-52 voltar de Pagina DNS sem verificar preserva metodo anterior e nao desliga VPN`() {
        val comVpn = ConfigBloqueio(setOf(Recurso.YT_SHORTS), metodoSites = MetodoSites.VPN_LOCAL)
        sistema.config = comVpn
        var desligouVpn = false
        val sistemaComVpn = object : Sistema by sistema {
            override fun desligarVpn() {
                desligouVpn = true
            }
        }
        estado.fluxo = estado.fluxo.abrirAjustes().abrirSites()
        estado.salvarSites(sistemaComVpn, MetodoSites.DNS_PRIVADO, PROVEDOR_PADRAO)
        estado.concluirPedido(sistemaComVpn, 1_000)
        assertEquals(Pagina.DNS, estado.fluxo.pagina)
        assertEquals(comVpn, sistema.config)
        assertFalse(desligouVpn)

        estado.cancelarDnsEmConfiguracao()
        assertEquals(comVpn, sistema.config)
        assertFalse(desligouVpn)
        assertNull(estado.dnsEmConfiguracao)
    }

    @Test
    fun `RN-52 estado voltar saindo de Pagina DNS limpa dnsEmConfiguracao`() {
        estado.fluxo = estado.fluxo.abrirSites()
        estado.salvarSites(sistema, MetodoSites.DNS_PRIVADO, PROVEDOR_PADRAO)
        assertEquals(Pagina.DNS, estado.fluxo.pagina)
        assertEquals(PROVEDOR_PADRAO, estado.dnsEmConfiguracao)

        estado.voltar()
        assertEquals(Pagina.SITES, estado.fluxo.pagina)
        assertNull(estado.dnsEmConfiguracao)
    }

    @Test
    fun `RN-52 confirmarDnsVerificado vindo de VPN_LOCAL desliga VPN e grava DNS_PRIVADO`() {
        val comVpn = ConfigBloqueio(setOf(Recurso.YT_SHORTS), metodoSites = MetodoSites.VPN_LOCAL)
        sistema.config = comVpn
        var desligouVpn = false
        val sistemaComVpn = object : Sistema by sistema {
            override fun desligarVpn() {
                desligouVpn = true
            }
        }
        estado.fluxo = estado.fluxo.abrirAjustes().abrirSites()
        estado.salvarSites(sistemaComVpn, MetodoSites.DNS_PRIVADO, "cloudflare-families")
        estado.concluirPedido(sistemaComVpn, 1_000)

        estado.confirmarDnsVerificado(sistemaComVpn)
        assertTrue(desligouVpn)
        assertEquals(MetodoSites.DNS_PRIVADO, sistema.config?.metodoSites)
        assertEquals("cloudflare-families", sistema.config?.provedorId)
        assertTrue(sistema.sites.jaFuncionou)
    }

    @Test
    fun `RN-42 sair do app descarta a troca de sites pendente`() {
        sistema.config = comDns
        estado.fluxo = estado.fluxo.abrirAjustes().abrirSites()
        estado.salvarSites(sistema, MetodoSites.NENHUM, PROVEDOR_PADRAO)
        assertEquals(MetodoSites.NENHUM to PROVEDOR_PADRAO, estado.sitesPendentes)
        estado.aoSairDoApp()
        assertEquals(Pagina.SITES, estado.fluxo.pagina)
        assertNull(estado.sitesPendentes)
        estado.concluirPedido(sistema, 1_000)
        assertEquals(comDns, sistema.config)
    }
}

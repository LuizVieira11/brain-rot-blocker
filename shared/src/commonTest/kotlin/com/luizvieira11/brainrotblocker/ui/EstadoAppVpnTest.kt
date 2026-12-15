package com.luizvieira11.brainrotblocker.ui

import com.luizvieira11.brainrotblocker.deteccao.AppAlvo
import com.luizvieira11.brainrotblocker.deteccao.Saude
import com.luizvieira11.brainrotblocker.regras.ConfigBloqueio
import com.luizvieira11.brainrotblocker.regras.EstadoSenha
import com.luizvieira11.brainrotblocker.regras.EstadoTempo
import com.luizvieira11.brainrotblocker.regras.Evento
import com.luizvieira11.brainrotblocker.regras.MetodoSites
import com.luizvieira11.brainrotblocker.regras.Recurso
import com.luizvieira11.brainrotblocker.regras.Tema
import com.luizvieira11.brainrotblocker.regras.TextoPausa
import com.luizvieira11.brainrotblocker.regras.TipoEvento
import com.luizvieira11.brainrotblocker.regras.navegadoresBloqueados
import com.luizvieira11.brainrotblocker.sites.EstadoSites
import com.luizvieira11.brainrotblocker.sites.LeituraDns
import com.luizvieira11.brainrotblocker.sites.PROVEDOR_PADRAO
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

private class SistemaVpnFalso(var senha: EstadoSenha = EstadoSenha()) : Sistema {
    var config: ConfigBloqueio? = ConfigBloqueio(
        recursos = setOf(Recurso.YT_SHORTS),
        metodoSites = MetodoSites.VPN_LOCAL,
    )
    var sites = EstadoSites(jaFuncionou = true)
    var vpnLigada = true
    var outraVpn = false
    var desligouVpnChamado = 0
    var ligouVpnChamado = 0
    var resultadoLigarVpn = true

    override fun vpnAtiva() = vpnLigada
    override fun outraVpnAtiva() = outraVpn
    override fun ligarVpn(aoResultado: (Boolean) -> Unit) {
        ligouVpnChamado++
        if (resultadoLigarVpn) vpnLigada = true
        aoResultado(resultadoLigarVpn)
    }
    override fun desligarVpn() {
        desligouVpnChamado++
        vpnLigada = false
    }
    override fun abrirVpnSistema() = true

    override fun dnsPrivado() = LeituraDns(ativo = false, nome = null, temRede = true)
    override fun abrirRede() = true
    override fun copiar(texto: String) = Unit
    override fun lerSites() = sites
    override fun salvarSites(sites: EstadoSites) {
        this.sites = sites
    }
    override fun lerSenha() = senha
    override fun salvarSenha(senha: EstadoSenha) {
        this.senha = senha
    }
    override fun lerConfig() = config
    override fun salvarConfig(config: ConfigBloqueio) {
        this.config = config
    }
    override fun tempoAtual() = EstadoTempo(tma = 1_000)
    override fun desativarAdmin() = Unit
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
    override fun adminAtivo() = false
    override fun ativarAdmin() = Unit
    override fun dataHora(epochMs: Long) = ""
}

class EstadoAppVpnTest {
    @Test
    fun `sair de VPN_LOCAL desliga a VPN`() {
        val sistema = SistemaVpnFalso()
        val estado = EstadoApp(primeiroUso = false)
        estado.salvarSites(sistema, MetodoSites.NENHUM, PROVEDOR_PADRAO)
        assertEquals(1, sistema.desligouVpnChamado)
        assertEquals(MetodoSites.NENHUM, sistema.config?.metodoSites)
    }

    @Test
    fun `desligar VPN pelo app exige senha e zera EstadoSites sem ativar RN-58`() {
        val sistema = SistemaVpnFalso(senha = EstadoSenha(hash = "h", sal = "s"))
        val estado = EstadoApp(primeiroUso = false)
        estado.fluxo = estado.fluxo.abrirSites().abrirVpn()

        estado.desligarVpnPeloApp(sistema)
        assertEquals(Pagina.PEDIR_SENHA, estado.fluxo.pagina)
        assertEquals(0, sistema.desligouVpnChamado)

        estado.concluirPedido(sistema, tma = 2_000L)
        assertEquals(1, sistema.desligouVpnChamado)
        assertFalse(sistema.sites.jaFuncionou)
        assertFalse(sistema.sites.desligadoPorFora)
        assertFalse(navegadoresBloqueados(temSenha = true, metodo = MetodoSites.VPN_LOCAL, sites = sistema.sites))
    }

    @Test
    fun `religar VPN nao exige senha`() {
        val sistema = SistemaVpnFalso(senha = EstadoSenha(hash = "h", sal = "s"))
        sistema.vpnLigada = false
        val estado = EstadoApp(primeiroUso = false)

        estado.religarVpn(sistema) {}
        assertEquals(1, sistema.ligouVpnChamado)
        assertTrue(sistema.vpnLigada)
    }

    @Test
    fun `adicionar dominio e livre e remover exige senha`() {
        val sistema = SistemaVpnFalso(senha = EstadoSenha(hash = "h", sal = "s"))
        val estado = EstadoApp(primeiroUso = false)
        estado.fluxo = estado.fluxo.abrirSites().abrirVpn()

        assertTrue(estado.adicionarSitePessoal(sistema, "  EXAMPLE.COM  "))
        assertEquals(listOf("example.com"), sistema.config?.listaPessoal)
        assertEquals(Pagina.VPN, estado.fluxo.pagina)

        estado.removerSitePessoal(sistema, "example.com")
        assertEquals(Pagina.PEDIR_SENHA, estado.fluxo.pagina)
        assertEquals(listOf("example.com"), sistema.config?.listaPessoal)

        estado.concluirPedido(sistema, tma = 2_000L)
        assertEquals(emptyList(), sistema.config?.listaPessoal)
    }

    @Test
    fun `salvar bloqueio de apps preserva listaPessoal`() {
        val sistema = SistemaVpnFalso()
        sistema.config = sistema.config?.copy(listaPessoal = listOf("example.com"))
        val estado = EstadoApp(primeiroUso = false)

        estado.comecarEdicao(sistema)
        estado.fluxo = estado.fluxo.avancar()
        estado.salvar(sistema)

        assertEquals(listOf("example.com"), sistema.config?.listaPessoal)
    }

    @Test
    fun `aoSairDoApp limpa siteRemoverPendente`() {
        val sistema = SistemaVpnFalso(senha = EstadoSenha(hash = "h", sal = "s"))
        sistema.config = sistema.config?.copy(listaPessoal = listOf("example.com"))
        val estado = EstadoApp(primeiroUso = false)
        estado.fluxo = estado.fluxo.abrirSites().abrirVpn()

        estado.removerSitePessoal(sistema, "example.com")
        assertEquals("example.com", estado.siteRemoverPendente)

        estado.aoSairDoApp()
        assertNull(estado.siteRemoverPendente)
    }

    @Test
    fun `fluxo navega para VPN e DIVULGACAO_VPN e volta corretamente`() {
        val fluxo = fluxoInicial(primeiroUso = false)
            .abrirSites()
            .abrirVpn()
        assertEquals(Pagina.VPN, fluxo.pagina)

        val divulgacao = fluxo.abrirDivulgacaoVpn()
        assertEquals(Pagina.DIVULGACAO_VPN, divulgacao.pagina)
        assertEquals(Pagina.VPN, divulgacao.voltar()?.pagina)
        assertEquals(Pagina.SITES, fluxo.voltar()?.pagina)
    }
}

package com.luizvieira11.brainrotblocker

import android.app.Application
import android.app.NotificationManager
import android.content.Intent
import android.net.VpnService
import com.luizvieira11.brainrotblocker.regras.ConfigBloqueio
import com.luizvieira11.brainrotblocker.regras.EstadoSenha
import com.luizvieira11.brainrotblocker.regras.MetodoSites
import com.luizvieira11.brainrotblocker.regras.Recurso
import com.luizvieira11.brainrotblocker.regras.TipoEvento
import com.luizvieira11.brainrotblocker.regras.navegadoresBloqueados
import com.luizvieira11.brainrotblocker.sites.EstadoSites
import java.io.FileOutputStream
import java.util.concurrent.Executors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.util.ReflectionHelpers

@RunWith(RobolectricTestRunner::class)
class DnsVpnServiceTest {
    private val app: Application get() = RuntimeEnvironment.getApplication()
    private val preferencias by lazy { Preferencias(app) }

    @Test
    fun `RN-56 RN-58 onRevoke grava desligadoPorFora registra VPN_DERRUBADA e NAVEGADORES_BLOQUEADOS e notifica`() {
        preferencias.salvarConfig(
            ConfigBloqueio(setOf(Recurso.YT_SHORTS), metodoSites = MetodoSites.VPN_LOCAL),
        )
        preferencias.salvarSenha(EstadoSenha(hash = "h", sal = "s"))
        preferencias.salvarSites(EstadoSites(jaFuncionou = true, desligadoPorFora = false))

        val controller = Robolectric.buildService(DnsVpnService::class.java).create()
        val service = controller.get()
        service.onRevoke()

        val sitesDepois = preferencias.lerSites()
        assertTrue(sitesDepois.desligadoPorFora)
        assertTrue(navegadoresBloqueados(temSenha = true, metodo = MetodoSites.VPN_LOCAL, sites = sitesDepois))
        assertEquals(
            listOf(TipoEvento.VPN_DERRUBADA, TipoEvento.NAVEGADORES_BLOQUEADOS),
            preferencias.lerHistorico().map { it.tipo },
        )

        val nm = app.getSystemService(NotificationManager::class.java)
        val notificacoes = shadowOf(nm).allNotifications
        assertTrue(notificacoes.isNotEmpty())
        controller.destroy()
    }

    @Test
    fun `RN-58 ACAO_DESLIGAR_APP zera EstadoSites sem ativar bloqueio de navegadores`() {
        preferencias.salvarConfig(
            ConfigBloqueio(setOf(Recurso.YT_SHORTS), metodoSites = MetodoSites.VPN_LOCAL),
        )
        preferencias.salvarSenha(EstadoSenha(hash = "h", sal = "s"))
        preferencias.salvarSites(EstadoSites(jaFuncionou = true, desligadoPorFora = false))

        val intent = Intent(app, DnsVpnService::class.java).setAction(DnsVpnService.ACAO_DESLIGAR_APP)
        val controller = Robolectric.buildService(DnsVpnService::class.java, intent)
            .create()
            .startCommand(0, 0)

        val sitesDepois = preferencias.lerSites()
        assertFalse(sitesDepois.jaFuncionou)
        assertFalse(sitesDepois.desligadoPorFora)
        assertFalse(navegadoresBloqueados(temSenha = true, metodo = MetodoSites.VPN_LOCAL, sites = sitesDepois))
        controller.destroy()
    }

    @Test
    fun `RN-33 BootReceiver atualiza TMA e registra queda se VPN sem permissao no boot`() {
        preferencias.salvarConfig(
            ConfigBloqueio(setOf(Recurso.YT_SHORTS), metodoSites = MetodoSites.VPN_LOCAL),
        )
        preferencias.salvarSites(EstadoSites(jaFuncionou = true, desligadoPorFora = false))
        // Em Robolectric sem ShadowVpnService preparado, VpnService.prepare(app) retorna Intent != null
        val semPermissao = VpnService.prepare(app) != null

        val receiver = BootReceiver()
        receiver.onReceive(app, Intent(Intent.ACTION_BOOT_COMPLETED))

        assertTrue(preferencias.tempoAtual().tma >= 0)
        if (semPermissao) {
            assertTrue(preferencias.lerSites().desligadoPorFora)
            assertTrue(TipoEvento.VPN_DERRUBADA in preferencias.lerHistorico().map { it.tipo })
        }
    }

    @Test
    fun `RN-55 despacharPacote com executor encerrado nao lanca RejectedExecutionException`() {
        val controller = Robolectric.buildService(DnsVpnService::class.java).create()
        val service = controller.get()
        ReflectionHelpers.setField(service, "rodando", true)
        val executor = Executors.newFixedThreadPool(1).apply { shutdownNow() }
        val saida = FileOutputStream(java.io.File.createTempFile("vpn", "test"))

        val aceito = service.despacharPacote(byteArrayOf(0x45), executor, saida)
        assertFalse(aceito)
        saida.close()
        controller.destroy()
    }

    @Test
    fun `RN-56 RN-58 troca de provedor com VPN ativa preserva jaFuncionou e queda posterior bloqueia navegadores`() {
        preferencias.salvarConfig(
            ConfigBloqueio(
                setOf(Recurso.YT_SHORTS),
                metodoSites = MetodoSites.VPN_LOCAL,
                provedorId = "cleanbrowsing-adult",
            ),
        )
        preferencias.salvarSenha(EstadoSenha(hash = "h", sal = "s"))
        preferencias.salvarSites(EstadoSites(jaFuncionou = true, desligadoPorFora = false))

        val controller = Robolectric.buildService(DnsVpnService::class.java).create()
        val service = controller.get()
        ReflectionHelpers.setStaticField(DnsVpnService::class.java, "ativa", true)

        // Simula troca de provedor com VPN ativa (tela zera EstadoSites antes de gravar config)
        preferencias.salvarSites(EstadoSites())
        preferencias.salvarConfig(
            ConfigBloqueio(
                setOf(Recurso.YT_SHORTS),
                metodoSites = MetodoSites.VPN_LOCAL,
                provedorId = "cloudflare-families",
            ),
        )
        ReflectionHelpers.callInstanceMethod<Unit>(service, "recarregarConfig")

        assertTrue(preferencias.lerSites().jaFuncionou)

        service.onRevoke()
        assertTrue(navegadoresBloqueados(temSenha = true, metodo = MetodoSites.VPN_LOCAL, sites = preferencias.lerSites()))
        controller.destroy()
    }

    @Test
    fun `RN-33 BootReceiver ignora intent com acao desconhecida`() {
        preferencias.salvarConfig(
            ConfigBloqueio(setOf(Recurso.YT_SHORTS), metodoSites = MetodoSites.VPN_LOCAL),
        )
        preferencias.salvarSites(EstadoSites(jaFuncionou = true, desligadoPorFora = false))

        BootReceiver().onReceive(app, Intent("com.example.ACAO_DESCONHECIDA"))

        assertFalse(preferencias.lerSites().desligadoPorFora)
        assertTrue(preferencias.lerHistorico().isEmpty())
    }
}

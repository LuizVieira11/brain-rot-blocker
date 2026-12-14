package com.luizvieira11.brainrotblocker

import android.app.Application
import android.content.ComponentName
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.Looper
import com.luizvieira11.brainrotblocker.regras.ConfigBloqueio
import com.luizvieira11.brainrotblocker.regras.EstadoSenha
import com.luizvieira11.brainrotblocker.regras.MetodoSites
import com.luizvieira11.brainrotblocker.regras.TipoEvento
import com.luizvieira11.brainrotblocker.sites.EstadoSites
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ServiceController
import org.robolectric.annotation.Config
import org.robolectric.util.ReflectionHelpers

@RunWith(RobolectricTestRunner::class)
@Config(shadows = [ShadowServicoAcessibilidade::class])
class BloqueioAccessibilityServiceTest {

    private val app: Application get() = RuntimeEnvironment.getApplication()
    private val preferencias by lazy { Preferencias(app) }
    private var controle: ServiceController<BloqueioAccessibilityService>? = null

    /** O estado em [preferencias] é gravado antes de chamar. */
    private fun conectar(): BloqueioAccessibilityService {
        val novo = Robolectric.buildService(BloqueioAccessibilityService::class.java).create()
        controle = novo
        ReflectionHelpers.callInstanceMethod<Unit>(novo.get(), "onServiceConnected")
        rodarPendentes()
        return novo.get()
    }

    private fun rodarPendentes() = shadowOf(Looper.getMainLooper()).idle()

    @After
    fun desligar() {
        controle?.destroy()
    }

    private fun sitesPorDns(provedorId: String) =
        ConfigBloqueio(emptySet(), metodoSites = MetodoSites.DNS_PRIVADO, provedorId = provedorId)

    @Test
    fun trocaDeProvedor_RN53_RN58_naoGeraAvisoFalsoDeDnsDesligado() {
        preferencias.salvarConfig(sitesPorDns("cleanbrowsing-adult"))
        preferencias.salvarSites(EstadoSites(jaFuncionou = true))
        val servico = conectar()
        entregarDnsPrivado(servico, "adult-filter-dns.cleanbrowsing.org")
        rodarPendentes()

        // A mesma ordem de `EstadoApp.gravarSites`: estado dos sites e depois a config.
        preferencias.salvarSites(EstadoSites())
        preferencias.salvarConfig(sitesPorDns("adguard-family"))
        rodarPendentes()

        assertEquals(EstadoSites(), preferencias.lerSites())
        assertFalse(preferencias.lerHistorico().any { it.tipo == TipoEvento.DNS_DESLIGADO })
    }

    @Test
    fun navegadorReativado_RN59_RN12_voltaAoFiltroDePacotes() {
        val navegador = "com.exemplo.navegador"
        preferencias.salvarSenha(EstadoSenha(hash = "hash-ficticio", sal = "sal-ficticio"))
        preferencias.salvarConfig(sitesPorDns("cleanbrowsing-adult"))
        preferencias.salvarSites(EstadoSites(jaFuncionou = true, desligadoPorFora = true))
        val servico = conectar()

        val componente = ComponentName(navegador, "$navegador.Principal")
        val pacotes = shadowOf(app.packageManager)
        pacotes.addActivityIfNotPresent(componente)
        pacotes.addIntentFilterForActivity(
            componente,
            IntentFilter(Intent.ACTION_VIEW).apply {
                addCategory(Intent.CATEGORY_BROWSABLE)
                addCategory(Intent.CATEGORY_DEFAULT)
                addDataScheme("http")
                addDataScheme("https")
            },
        )
        // Pré-condições: o sistema já o vê como navegador, o serviço ainda não.
        val endereco = Intent(Intent.ACTION_VIEW, Uri.parse("https://example.com"))
            .addCategory(Intent.CATEGORY_BROWSABLE)
        assertTrue(app.packageManager.queryIntentActivities(endereco, 0).any { it.activityInfo.packageName == navegador })
        assertArrayEquals(arrayOf(app.packageName), servico.serviceInfo.packageNames)

        app.sendBroadcast(Intent(Intent.ACTION_PACKAGE_CHANGED, Uri.parse("package:$navegador")))
        rodarPendentes()

        assertTrue(
            "packageNames=${servico.serviceInfo.packageNames.toList()}",
            navegador in servico.serviceInfo.packageNames,
        )
    }
}

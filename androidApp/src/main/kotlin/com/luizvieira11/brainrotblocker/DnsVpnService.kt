package com.luizvieira11.brainrotblocker

import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.ServiceInfo
import android.net.VpnService
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import com.luizvieira11.brainrotblocker.regras.MetodoSites
import com.luizvieira11.brainrotblocker.regras.concluirEsqueci
import com.luizvieira11.brainrotblocker.regras.navegadoresBloqueados
import com.luizvieira11.brainrotblocker.regras.temSenha
import com.luizvieira11.brainrotblocker.regras.textoVpnAtiva
import com.luizvieira11.brainrotblocker.regras.textoVpnDerrubada
import com.luizvieira11.brainrotblocker.sites.CacheDns
import com.luizvieira11.brainrotblocker.sites.ResolvedorDns
import com.luizvieira11.brainrotblocker.sites.VPN_IPV4_DNS
import com.luizvieira11.brainrotblocker.sites.VPN_IPV4_LOCAL
import com.luizvieira11.brainrotblocker.sites.VPN_IPV6_DNS
import com.luizvieira11.brainrotblocker.sites.VPN_IPV6_LOCAL
import com.luizvieira11.brainrotblocker.sites.eventosSites
import com.luizvieira11.brainrotblocker.sites.extrairPacoteUdp
import com.luizvieira11.brainrotblocker.sites.montarRespostaUdp
import com.luizvieira11.brainrotblocker.sites.observarVpn
import com.luizvieira11.brainrotblocker.sites.provedor
import com.luizvieira11.brainrotblocker.sites.vpnDesligadaPeloApp
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.RejectedExecutionException
import kotlinx.coroutines.runBlocking

internal class DnsVpnService : VpnService() {

    private lateinit var preferencias: Preferencias
    private val principal = Handler(Looper.getMainLooper())
    private val cache = CacheDns()
    private val resolvedor = ResolvedorDns(cache) { SystemClock.elapsedRealtime() }
    private val writeLock = Any()

    @Volatile
    private var listaPessoalAtual: List<String> = emptyList()

    @Volatile
    private var provedorIdAtual: String = com.luizvieira11.brainrotblocker.sites.PROVEDOR_PADRAO

    @Volatile
    private var rodando = false

    private var tun: ParcelFileDescriptor? = null
    private var threadLeitura: Thread? = null
    private var pool: ExecutorService? = null
    private lateinit var clienteDoT: ClienteDoT

    private val ouvinteConfig = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
        principal.post { recarregarConfig() }
    }

    override fun onCreate() {
        super.onCreate()
        preferencias = Preferencias(this)
        clienteDoT = ClienteDoT(
            provedor = { provedor(provedorIdAtual) },
            protegerSocket = { socket -> protect(socket) },
        )
        carregarConfigAtual()
        preferencias.ouvirConfig(ouvinteConfig)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACAO_DESLIGAR_APP) {
            preferencias.salvarSites(vpnDesligadaPeloApp(preferencias.lerSites()))
            encerrar()
            return START_NOT_STICKY
        }

        if (prepare(this) != null) {
            tratarQuedaPorFora()
            stopSelf()
            return START_NOT_STICKY
        }

        if (!iniciarPrimeiroPlano()) {
            tratarQuedaPorFora()
            stopSelf()
            return START_NOT_STICKY
        }

        if (tun == null && !abrirTunel()) {
            tratarQuedaPorFora()
            stopSelf()
            return START_NOT_STICKY
        }

        ativa = true
        val tma = preferencias.tempoAtual().tma
        preferencias.salvarSites(observarVpn(preferencias.lerSites(), ativa = true, tma = tma).first)
        return START_STICKY
    }

    override fun onRevoke() {
        tratarQuedaPorFora()
        encerrar()
        super.onRevoke()
    }

    override fun onDestroy() {
        ativa = false
        rodando = false
        preferencias.deixarDeOuvirConfig(ouvinteConfig)
        fecharTunel()
        clienteDoT.fechar()
        stopForeground(STOP_FOREGROUND_REMOVE)
        super.onDestroy()
    }

    private fun carregarConfigAtual() {
        val config = preferencias.lerConfig()
        if (config != null) {
            listaPessoalAtual = config.listaPessoal
            provedorIdAtual = config.provedorId
        }
    }

    private fun recarregarConfig() {
        val config = preferencias.lerConfig() ?: return
        if (config.metodoSites != MetodoSites.VPN_LOCAL) {
            encerrar()
            return
        }
        val mudouProvedor = provedorIdAtual != config.provedorId
        listaPessoalAtual = config.listaPessoal
        provedorIdAtual = config.provedorId
        if (mudouProvedor) {
            cache.limpar()
            clienteDoT.fechar()
            if (ativa) {
                val tma = preferencias.tempoAtual().tma
                preferencias.salvarSites(observarVpn(preferencias.lerSites(), ativa = true, tma = tma).first)
            }
        }
    }

    private fun iniciarPrimeiroPlano(): Boolean {
        val notif = runBlocking { notificacaoVpn(this@DnsVpnService, textoVpnAtiva()) }
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(ID_VPN, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_SYSTEM_EXEMPTED)
            } else {
                startForeground(ID_VPN, notif)
            }
            true
        } catch (_: SecurityException) {
            false
        } catch (_: IllegalStateException) {
            false
        }
    }

    private fun abrirTunel(): Boolean {
        val builder = Builder()
            .setSession(getString(R.string.app_name))
            .addAddress(VPN_IPV4_LOCAL, 32)
            .addRoute(VPN_IPV4_DNS, 32)
            .addDnsServer(VPN_IPV4_DNS)
            .addAddress(VPN_IPV6_LOCAL, 128)
            .addRoute(VPN_IPV6_DNS, 128)
            .addDnsServer(VPN_IPV6_DNS)
        try {
            builder.addDisallowedApplication(packageName)
        } catch (_: Exception) {
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            builder.setMetered(false)
        }
        val fd = builder.establish() ?: return false
        tun = fd
        rodando = true
        val executor = Executors.newFixedThreadPool(4).also { pool = it }
        val input = FileInputStream(fd.fileDescriptor)
        val output = FileOutputStream(fd.fileDescriptor)
        threadLeitura = Thread({
            val buf = ByteArray(32_767)
            while (rodando) {
                val n = try {
                    input.read(buf)
                } catch (_: IOException) {
                    break
                }
                if (n <= 0) continue
                val pacote = buf.copyOf(n)
                if (!despacharPacote(pacote, executor, output)) break
            }
        }, "DnsVpnTun").apply { start() }
        return true
    }

    internal fun despacharPacote(
        pacote: ByteArray,
        executor: ExecutorService,
        output: FileOutputStream,
    ): Boolean {
        if (!rodando) return false
        return try {
            executor.execute { processarPacote(pacote, output) }
            true
        } catch (_: RejectedExecutionException) {
            false
        }
    }

    private fun processarPacote(pacote: ByteArray, output: FileOutputStream) {
        val udp = extrairPacoteUdp(pacote) ?: return
        if (udp.portaDestino != 53 || udp.payload.size < 12) return
        val respostaDns = resolvedor.resolver(udp.payload, listaPessoalAtual, clienteDoT)
        if (respostaDns.size < 12) return
        val pacoteResposta = montarRespostaUdp(udp, respostaDns)
        if (pacoteResposta.isEmpty()) return
        synchronized(writeLock) {
            try {
                output.write(pacoteResposta)
            } catch (_: IOException) {
            }
        }
    }

    private fun fecharTunel() {
        rodando = false
        try {
            tun?.close()
        } catch (_: IOException) {
        } finally {
            tun = null
        }
        pool?.shutdownNow()
        pool = null
        threadLeitura?.interrupt()
        threadLeitura = null
    }

    private fun encerrar() {
        ativa = false
        fecharTunel()
        stopSelf()
    }

    private fun tratarQuedaPorFora() {
        val config = preferencias.lerConfig() ?: return
        if (config.metodoSites != MetodoSites.VPN_LOCAL) return
        val tma = preferencias.tempoAtual().tma
        val antes = preferencias.lerSites()
        val (depois, avisa) = observarVpn(antes, ativa = false, tma = tma)
        preferencias.salvarSites(depois)
        val temSenha = temSenha(concluirEsqueci(preferencias.lerSenha(), tma), tma)
        eventosSites(antes, depois, temSenha, MetodoSites.VPN_LOCAL).forEach { preferencias.registrar(it) }
        if (avisa) {
            val nav = navegadoresBloqueados(temSenha, MetodoSites.VPN_LOCAL, depois)
            runBlocking { notificarSites(this@DnsVpnService, textoVpnDerrubada(nav)) }
        }
    }

    companion object {
        const val ACAO_LIGAR = "com.luizvieira11.brainrotblocker.LIGAR_VPN"
        const val ACAO_DESLIGAR_APP = "com.luizvieira11.brainrotblocker.DESLIGAR_VPN_APP"

        @Volatile
        var ativa: Boolean = false
            private set
    }
}

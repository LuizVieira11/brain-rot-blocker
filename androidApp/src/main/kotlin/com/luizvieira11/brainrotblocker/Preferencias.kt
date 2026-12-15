package com.luizvieira11.brainrotblocker

import android.content.Context
import android.content.SharedPreferences
import android.os.SystemClock
import android.provider.Settings
import com.luizvieira11.brainrotblocker.deteccao.AppAlvo
import com.luizvieira11.brainrotblocker.deteccao.Saude
import com.luizvieira11.brainrotblocker.deteccao.saudeDeMapa
import com.luizvieira11.brainrotblocker.deteccao.saudeParaMapa
import com.luizvieira11.brainrotblocker.regras.ConfigBloqueio
import com.luizvieira11.brainrotblocker.regras.EstadoSenha
import com.luizvieira11.brainrotblocker.regras.Evento
import com.luizvieira11.brainrotblocker.regras.TipoEvento
import com.luizvieira11.brainrotblocker.regras.estadoSenhaDeMapa
import com.luizvieira11.brainrotblocker.regras.historicoDeTexto
import com.luizvieira11.brainrotblocker.regras.historicoParaTexto
import com.luizvieira11.brainrotblocker.regras.registrar
import com.luizvieira11.brainrotblocker.regras.EstadoTempo
import com.luizvieira11.brainrotblocker.regras.Tema
import com.luizvieira11.brainrotblocker.regras.temaDeMapa
import com.luizvieira11.brainrotblocker.regras.temaParaMapa
import com.luizvieira11.brainrotblocker.regras.atualizarTma
import com.luizvieira11.brainrotblocker.regras.configDeMapa
import com.luizvieira11.brainrotblocker.regras.estadoTempoDeMapa
import com.luizvieira11.brainrotblocker.regras.paraMapa
import com.luizvieira11.brainrotblocker.sites.EstadoSites
import com.luizvieira11.brainrotblocker.sites.estadoSitesDeMapa
import com.luizvieira11.brainrotblocker.sites.paraMapa

/**
 * Spec 6.2: SharedPreferences privadas. `config` só as telas gravam; `saude`, só o serviço. `tempo`, `senha`,
 * `sites` e `historico` têm mais de um escritor (telas, serviço e receiver): sempre ler, alterar e gravar na thread
 * principal, sem suspensão no meio.
 */
internal class Preferencias(context: Context) {
    private val resolver = context.contentResolver
    private val config = context.getSharedPreferences("config", Context.MODE_PRIVATE)
    private val tempo = context.getSharedPreferences("tempo", Context.MODE_PRIVATE)
    private val saude = context.getSharedPreferences("saude", Context.MODE_PRIVATE)

    private val senha = context.getSharedPreferences("senha", Context.MODE_PRIVATE)
    private val historico = context.getSharedPreferences("historico", Context.MODE_PRIVATE)
    private val sites = context.getSharedPreferences("sites", Context.MODE_PRIVATE)

    fun lerSites(): EstadoSites =
        estadoSitesDeMapa(sites.all.mapNotNull { (chave, valor) -> (valor as? String)?.let { chave to it } }.toMap())

    fun salvarSites(estado: EstadoSites) {
        val edicao = sites.edit().clear()
        estado.paraMapa().forEach { (chave, valor) -> edicao.putString(chave, valor) }
        edicao.apply()
    }

    fun ouvirSites(ouvinte: SharedPreferences.OnSharedPreferenceChangeListener) =
        sites.registerOnSharedPreferenceChangeListener(ouvinte)

    fun deixarDeOuvirSites(ouvinte: SharedPreferences.OnSharedPreferenceChangeListener) =
        sites.unregisterOnSharedPreferenceChangeListener(ouvinte)

    /** Como gravado: a remoção pelo "esqueci" (RN-44) é conferida por quem lê. */
    fun lerSenha(): EstadoSenha =
        estadoSenhaDeMapa(senha.all.mapNotNull { (chave, valor) -> (valor as? String)?.let { chave to it } }.toMap())

    fun salvarSenha(estado: EstadoSenha) {
        val edicao = senha.edit().clear()
        estado.paraMapa().forEach { (chave, valor) -> edicao.putString(chave, valor) }
        edicao.apply()
    }

    fun ouvirSenha(ouvinte: SharedPreferences.OnSharedPreferenceChangeListener) =
        senha.registerOnSharedPreferenceChangeListener(ouvinte)

    fun deixarDeOuvirSenha(ouvinte: SharedPreferences.OnSharedPreferenceChangeListener) =
        senha.unregisterOnSharedPreferenceChangeListener(ouvinte)

    fun lerHistorico(): List<Evento> = historicoDeTexto(historico.getString("eventos", null).orEmpty())

    /** RN-46. */
    fun registrar(tipo: TipoEvento, quandoEpochMs: Long = System.currentTimeMillis()) {
        val lista = registrar(lerHistorico(), Evento(tipo, quandoEpochMs))
        historico.edit().putString("eventos", historicoParaTexto(lista)).apply()
    }

    /** Nulo: o primeiro uso ainda não foi concluído. */
    fun lerConfig(): ConfigBloqueio? =
        configDeMapa(config.all.mapNotNull { (chave, valor) -> (valor as? String)?.let { chave to it } }.toMap())

    /** Sem `clear`: o arquivo guarda também o tema. */
    fun salvarConfig(nova: ConfigBloqueio) {
        val edicao = config.edit()
        nova.paraMapa().forEach { (chave, valor) -> edicao.putString(chave, valor) }
        edicao.apply()
    }

    fun lerTema(): Tema = temaDeMapa(listOfNotNull(config.getString("tema", null)?.let { "tema" to it }).toMap())

    fun salvarTema(tema: Tema) {
        val edicao = config.edit()
        temaParaMapa(tema).forEach { (chave, valor) -> edicao.putString(chave, valor) }
        edicao.apply()
    }

    var pediuNotificacoes: Boolean
        get() = config.getBoolean("pediuNotificacoes", false)
        set(valor) = config.edit().putBoolean("pediuNotificacoes", valor).apply()

    /** O Android guarda o ouvinte por referência fraca: quem chama o mantém num campo. */
    fun ouvirConfig(ouvinte: SharedPreferences.OnSharedPreferenceChangeListener) =
        config.registerOnSharedPreferenceChangeListener(ouvinte)

    fun deixarDeOuvirConfig(ouvinte: SharedPreferences.OnSharedPreferenceChangeListener) =
        config.unregisterOnSharedPreferenceChangeListener(ouvinte)

    /** O estado gravado com o TMA em dia (RN-29). */
    fun tempoAtual(): EstadoTempo = atualizarTma(
        estadoTempoDeMapa(tempo.longs()),
        SystemClock.elapsedRealtime(),
        Settings.Global.getInt(resolver, Settings.Global.BOOT_COUNT, -1).takeIf { it >= 0 },
    )

    fun salvar(estado: EstadoTempo) = tempo.gravar(estado.paraMapa())

    fun ouvirTempo(ouvinte: SharedPreferences.OnSharedPreferenceChangeListener) =
        tempo.registerOnSharedPreferenceChangeListener(ouvinte)

    fun deixarDeOuvirTempo(ouvinte: SharedPreferences.OnSharedPreferenceChangeListener) =
        tempo.unregisterOnSharedPreferenceChangeListener(ouvinte)

    fun lerSaude(): Map<AppAlvo, Saude> = saudeDeMapa(saude.longs())

    fun salvarSaude(estado: Map<AppAlvo, Saude>) = saude.gravar(saudeParaMapa(estado))

    private fun SharedPreferences.longs(): Map<String, Long> =
        all.mapNotNull { (chave, valor) -> (valor as? Long)?.let { chave to it } }.toMap()

    private fun SharedPreferences.gravar(mapa: Map<String, Long>) {
        val edicao = edit().clear()
        mapa.forEach { (chave, valor) -> edicao.putLong(chave, valor) }
        edicao.apply()
    }
}

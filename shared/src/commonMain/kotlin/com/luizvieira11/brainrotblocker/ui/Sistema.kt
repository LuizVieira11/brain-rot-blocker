package com.luizvieira11.brainrotblocker.ui

import com.luizvieira11.brainrotblocker.deteccao.AppAlvo
import com.luizvieira11.brainrotblocker.deteccao.Saude
import com.luizvieira11.brainrotblocker.regras.ConfigBloqueio
import com.luizvieira11.brainrotblocker.regras.EstadoSenha
import com.luizvieira11.brainrotblocker.regras.Evento
import com.luizvieira11.brainrotblocker.regras.TipoEvento
import com.luizvieira11.brainrotblocker.regras.EstadoTempo
import com.luizvieira11.brainrotblocker.regras.Tema
import com.luizvieira11.brainrotblocker.regras.TextoPausa
import com.luizvieira11.brainrotblocker.sites.EstadoSites
import com.luizvieira11.brainrotblocker.sites.LeituraDns

data class Permissoes(val acessibilidade: Boolean, val bateriaLiberada: Boolean, val notificacoes: Boolean)

/** Spec 6.4: o que as telas precisam do Android. Tudo na thread principal, exceto as `suspend`. */
interface Sistema {
    /** Android 13+: há permissão de notificação e idioma por app. */
    val android13: Boolean
    val versaoApp: String
    val hora24: Boolean

    fun permissoes(): Permissoes

    /** Falso: a tela do sistema não abriu. */
    fun abrirAcessibilidade(): Boolean
    fun abrirBateria()
    fun pedirNotificacoes()
    fun abrirIdioma()

    /** Nulo: não instalado. */
    fun versaoInstalada(app: AppAlvo): Long?

    fun lerConfig(): ConfigBloqueio?
    fun salvarConfig(config: ConfigBloqueio)
    fun lerTema(): Tema
    fun salvarTema(tema: Tema)
    fun lerSaude(): Map<AppAlvo, Saude>

    /** Para alterar o tempo: ler, alterar e gravar na mesma chamada, sem suspender (o serviço grava o mesmo). */
    fun tempoAtual(): EstadoTempo
    fun salvarTempo(tempo: EstadoTempo)

    fun agoraEpochMs(): Long
    fun offsetFusoMin(epochMs: Long): Int

    fun mostrarPausa(textos: TextoPausa, fimEpochMs: Long)
    fun cancelarPausa()

    fun ajustarBarras(topoEscuro: Boolean, baixoEscuro: Boolean)

    /** Já sem a senha se a espera de 48 h venceu (RN-44). */
    fun lerSenha(): EstadoSenha
    fun salvarSenha(senha: EstadoSenha)

    /** PBKDF2 fora da thread principal (RN-40). */
    suspend fun criarSenha(senha: String): EstadoSenha
    suspend fun confereSenha(senha: String, estado: EstadoSenha): Boolean

    fun lerHistorico(): List<Evento>
    fun registrar(tipo: TipoEvento)

    fun adminAtivo(): Boolean
    fun ativarAdmin()
    fun desativarAdmin()

    fun dataHora(epochMs: Long): String

    /** RN-52: o DNS Privado da rede padrão agora. */
    fun dnsPrivado(): LeituraDns

    /** Falso: a tela do sistema não abriu. */
    fun abrirRede(): Boolean
    fun copiar(texto: String)

    /** O serviço grava o mesmo: ler, alterar e gravar na mesma chamada, sem suspender. */
    fun lerSites(): EstadoSites
    fun salvarSites(sites: EstadoSites)

    /** VPN local de DNS (Etapa 10). */
    fun vpnAtiva(): Boolean
    fun outraVpnAtiva(): Boolean
    fun ligarVpn(aoResultado: (Boolean) -> Unit)
    fun desligarVpn()
    fun abrirVpnSistema(): Boolean
}

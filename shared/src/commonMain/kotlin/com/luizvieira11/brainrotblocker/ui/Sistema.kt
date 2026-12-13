package com.luizvieira11.brainrotblocker.ui

import com.luizvieira11.brainrotblocker.deteccao.AppAlvo
import com.luizvieira11.brainrotblocker.deteccao.Saude
import com.luizvieira11.brainrotblocker.regras.ConfigBloqueio
import com.luizvieira11.brainrotblocker.regras.EstadoTempo
import com.luizvieira11.brainrotblocker.regras.Tema
import com.luizvieira11.brainrotblocker.regras.TextoPausa

data class Permissoes(val acessibilidade: Boolean, val bateriaLiberada: Boolean, val notificacoes: Boolean)

/** Spec 6.4: o que as telas precisam do Android. Tudo na thread principal. */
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
}

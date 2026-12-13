package com.luizvieira11.brainrotblocker

import android.content.Context
import android.content.SharedPreferences
import com.luizvieira11.brainrotblocker.deteccao.AppAlvo
import com.luizvieira11.brainrotblocker.deteccao.Saude
import com.luizvieira11.brainrotblocker.deteccao.saudeDeMapa
import com.luizvieira11.brainrotblocker.deteccao.saudeParaMapa
import com.luizvieira11.brainrotblocker.regras.EstadoTempo
import com.luizvieira11.brainrotblocker.regras.estadoTempoDeMapa
import com.luizvieira11.brainrotblocker.regras.paraMapa

/** Spec 6.2: SharedPreferences privadas. */
internal class Preferencias(context: Context) {
    private val tempo = context.getSharedPreferences("tempo", Context.MODE_PRIVATE)
    private val saude = context.getSharedPreferences("saude", Context.MODE_PRIVATE)

    fun lerTempo(): EstadoTempo = estadoTempoDeMapa(tempo.longs())

    fun salvar(estado: EstadoTempo) = tempo.gravar(estado.paraMapa())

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

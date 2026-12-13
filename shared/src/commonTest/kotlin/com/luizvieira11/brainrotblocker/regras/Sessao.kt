package com.luizvieira11.brainrotblocker.regras

import com.luizvieira11.brainrotblocker.deteccao.IG_ABA_BUSCA
import com.luizvieira11.brainrotblocker.deteccao.IG_CAMPO_BUSCA
import com.luizvieira11.brainrotblocker.deteccao.IG_GRADE
import com.luizvieira11.brainrotblocker.deteccao.IG_ITEM_MENU
import com.luizvieira11.brainrotblocker.deteccao.IG_LOGO
import com.luizvieira11.brainrotblocker.deteccao.classificarPorIds

internal const val PACOTE_IG = "com.instagram.android"

/* Cada tela: ID visível -> se cada nó está selecionado, como na sonda. */
internal val GRADE = mapOf(IG_ABA_BUSCA to listOf(true), IG_GRADE to listOf(false, false), IG_CAMPO_BUSCA to listOf(false))
internal val GRADE_SEM_CAMPO = GRADE - IG_CAMPO_BUSCA
internal val BUSCA = mapOf(IG_CAMPO_BUSCA to listOf(false))
internal val PERFIL = emptyMap<String, List<Boolean>>()
internal val FEED = mapOf(IG_ABA_BUSCA to listOf(false), IG_LOGO to listOf(false))
internal val FEED_ROLADO = mapOf(IG_ABA_BUSCA to listOf(false))
internal val SEGUINDO = emptyMap<String, List<Boolean>>()
internal val ABA_REELS = mapOf("com.instagram.android:id/clips_tab" to listOf(true), IG_ABA_BUSCA to listOf(false))
internal fun menu(itens: Int = 2) = mapOf(IG_ITEM_MENU to List(itens) { false })

/** Repete o que o serviço faz numa leitura: consulta por ID e [passo]. */
internal class Sessao(
    private val recursos: Set<Recurso>,
    private val modo: ModoExplorar = ModoExplorar.SO_BUSCA,
) {
    private var estado = EstadoServico()
    val feitas = mutableListOf<Acao>()

    fun ler(agoraMs: Long, nos: Map<String, List<Boolean>>, ok: Boolean = true): Acao {
        val achados = mutableMapOf<String, List<Boolean>>()
        val tela = classificarPorIds(PACOTE_IG, recursos) { id -> nos[id]?.also { achados[id] = it }?.any { it } }
        val (acao, novo) = passo(estado, recursos, modo, PACOTE_IG, tela, achados, false, agoraMs, agoraMs) { ok }
        estado = novo
        feitas += acao
        return acao
    }
}

package com.luizvieira11.brainrotblocker.regras

import com.luizvieira11.brainrotblocker.deteccao.IG_ITEM_MENU
import com.luizvieira11.brainrotblocker.deteccao.IG_LOGO
import com.luizvieira11.brainrotblocker.deteccao.Tela
import kotlin.test.Test
import kotlin.test.assertEquals

class VigenteTest {

    /* 1970-01-01, quinta, 23:00 UTC. */
    private val agora = 23 * 60 * MINUTO_MS
    private val quinta = setOf(DiaSemana.QUI)

    @Test
    fun `RN-28 tabela verdade de modo, pausa e protecao`() {
        val modos = mapOf(
            "sempre" to (ConfigBloqueio(emptySet()) to true),
            "horario dentro" to (
                ConfigBloqueio(emptySet(), modo = Modo.HORARIOS, faixas = listOf(Faixa(22 * 60, 2 * 60, quinta))) to true
                ),
            "horario fora" to (
                ConfigBloqueio(emptySet(), modo = Modo.HORARIOS, faixas = listOf(Faixa(8 * 60, 9 * 60, quinta))) to false
                ),
            "limite esgotado" to (ConfigBloqueio(emptySet(), modo = Modo.LIMITE_DIARIO, limiteMin = 5) to true),
            "limite sobrando" to (ConfigBloqueio(emptySet(), modo = Modo.LIMITE_DIARIO, limiteMin = 10) to false),
        )
        val tempo = EstadoTempo(tma = 1_000, consumoDia = 0, consumoMs = 5 * MINUTO_MS)
        for ((nome, par) in modos) {
            val (config, noModo) = par
            for (pausa in listOf(false, true)) {
                for (protecao in listOf(false, true)) {
                    assertEquals(
                        protecao && !pausa && noModo,
                        vigente(
                            config.copy(protecaoLigada = protecao),
                            tempo.copy(pausaAteTma = if (pausa) 2_000 else null),
                            false, agora, 0,
                        ),
                        "$nome pausa=$pausa protecao=$protecao",
                    )
                }
            }
        }
    }

    private fun ler(
        estado: EstadoServico,
        tela: Tela,
        nos: Map<String, List<Boolean>>,
        agoraMs: Long,
        vigente: Boolean,
        pacote: String = PACOTE_IG,
    ) = passo(
        estado, setOf(Recurso.YT_SHORTS, Recurso.IG_PARA_VOCE, Recurso.IG_EXPLORAR, Recurso.TIKTOK_APP),
        ModoExplorar.SO_BUSCA, pacote, tela, nos, false, agoraMs, agoraMs, vigente,
    )

    @Test
    fun `RN-28 fora de vigencia nada bloqueado age`() {
        val short = ler(EstadoServico(), Tela.YT_SHORTS_PLAYER, emptyMap(), 1_000, false, "com.google.android.youtube")
        assertEquals(Acao.Nenhuma, short.first)
        val tiktok = ler(EstadoServico(), Tela.DESCONHECIDA, emptyMap(), 1_000, false, "com.zhiliaoapp.musically")
        assertEquals(Acao.Nenhuma, tiktok.first)
    }

    @Test
    fun `RN-28 fora de vigencia nao sai toque`() {
        assertEquals(Acao.Nenhuma, ler(EstadoServico(), Tela.IG_FEED_PARA_VOCE, FEED, 1_000, false).first)
        assertEquals(Acao.Nenhuma, ler(EstadoServico(), Tela.IG_EXPLORAR_GRADE, GRADE, 1_000, false).first)
    }

    @Test
    fun `RN-27 RN-11 toque guardado antes da pausa nao age na volta`() {
        val (toque, comLogo) = ler(EstadoServico(), Tela.IG_FEED_PARA_VOCE, mapOf(IG_LOGO to listOf(false)), 1_000, true)
        assertEquals(Acao.Clicar(IG_LOGO, Recurso.IG_PARA_VOCE), toque)
        val (_, pausado) = ler(comLogo, Tela.IG_SEGURA, emptyMap(), 1_500, false)
        assertEquals(EstadoServico(saida = comLogo.saida), pausado)
        // O menu agora aberto é da pessoa.
        val menu = mapOf(IG_ITEM_MENU to listOf(false, false))
        assertEquals(Acao.Nenhuma, ler(pausado, Tela.IG_FEED_PARA_VOCE, menu, 2_000, true).first)
    }
}

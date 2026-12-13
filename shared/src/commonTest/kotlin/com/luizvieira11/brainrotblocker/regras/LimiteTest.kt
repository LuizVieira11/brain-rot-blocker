package com.luizvieira11.brainrotblocker.regras

import com.luizvieira11.brainrotblocker.deteccao.Tela
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

private const val HORA_MS = 60 * MINUTO_MS

/** 2026-03-10 23:58:00 UTC, terça (dia 20522). */
private const val T2358 = 1773187080000L
private const val DIA = 20522L

class LimiteTest {

    private val cinco = ConfigBloqueio(emptySet(), modo = Modo.LIMITE_DIARIO, limiteMin = 5)

    private fun vale(tempo: EstadoTempo, epochMs: Long, config: ConfigBloqueio = cinco) =
        vigente(config, tempo, temSenha = false, agoraEpochMs = epochMs, offsetFusoMin = 0)

    private fun meioDia(dia: Long, msNoDia: Long = 12 * HORA_MS) = dataLocal(dia * DIA_MS + msNoDia, 0)

    @Test
    fun `RN-23 valor de 5 a 240 em passos de 5 e ao menos um dia`() {
        val dias = setOf(DiaSemana.SEG)
        assertTrue(limiteValido(5, dias))
        assertTrue(limiteValido(240, dias))
        listOf(0, 4, 7, 245).forEach { assertFalse(limiteValido(it, dias), "$it") }
        assertFalse(limiteValido(30, emptySet()))
    }

    @Test
    fun `RN-24 consumo igual ao limite bloqueia e um ms antes libera`() {
        val cheio = EstadoTempo(consumoDia = DIA, consumoMs = 5 * MINUTO_MS)
        assertTrue(vale(cheio, T2358))
        assertFalse(vale(cheio.copy(consumoMs = 5 * MINUTO_MS - 1), T2358))
    }

    @Test
    fun `RN-23 dia nao marcado libera`() {
        val cheio = EstadoTempo(consumoDia = DIA, consumoMs = 5 * MINUTO_MS)
        assertFalse(vale(cheio, T2358, cinco.copy(diasLimite = DiaSemana.entries.toSet() - DiaSemana.TER)))
        assertTrue(vale(cheio, T2358, cinco.copy(diasLimite = setOf(DiaSemana.TER))))
    }

    @Test
    fun `RN-25 amostras de 5 s somam e a primeira so marca a base`() {
        var tempo = EstadoTempo()
        var base: Long? = null
        for (agora in 0L..15_000L step 5_000L) {
            val (novo, b) = amostrar(tempo, meioDia(DIA), base, true, agora)
            tempo = novo
            base = b
        }
        assertEquals(15_000, tempo.consumoMs)
        assertEquals(DIA, tempo.consumoDia)
    }

    @Test
    fun `RN-25 intervalo de 30 s conta e de 31 s nao`() {
        val antes = EstadoTempo(consumoDia = DIA, consumoMs = 1_000)
        assertEquals(31_000, amostrar(antes, meioDia(DIA), 0, true, 30_000).first.consumoMs)
        assertEquals(1_000, amostrar(antes, meioDia(DIA), 0, true, 31_000).first.consumoMs)
    }

    // Regressão: fora dos apps monitorados a raiz vem nula e a base sobrevivia, contando a tela inicial.
    @Test
    fun `RN-25 raiz nula apaga a base e o tempo fora nao conta`() {
        val (antes, base) = amostrar(EstadoTempo(), meioDia(DIA), null, true, 0)
        val semTela = baseDaAmostra(base, telaProvada = false)
        assertEquals(0, amostrar(antes, meioDia(DIA), semTela, true, 20_000).first.consumoMs)
    }

    // Sem zerar a base, sair da tela por 25 s e voltar contaria o tempo fora (cabe nos 30 s).
    @Test
    fun `RN-25 leitura nao contavel zera a base`() {
        val antes = EstadoTempo(consumoDia = DIA, consumoMs = 1_000)
        val (fora, base) = amostrar(antes, meioDia(DIA), 0, false, 5_000)
        assertEquals(antes, fora)
        assertNull(base)
        assertEquals(1_000, amostrar(fora, meioDia(DIA), base, true, 30_000).first.consumoMs)
    }

    @Test
    fun `RN-25 tela contavel so dos itens marcados`() {
        val yt = "com.google.android.youtube"
        val ig = "com.instagram.android"
        val tiktok = "com.zhiliaoapp.musically"
        assertTrue(telaContavel(setOf(Recurso.TIKTOK_APP), tiktok, Tela.DESCONHECIDA))
        assertTrue(telaContavel(setOf(Recurso.YT_APP), yt, Tela.YT_SEGURA))
        assertTrue(telaContavel(setOf(Recurso.YT_SHORTS), yt, Tela.YT_SHORTS_PLAYER))
        assertFalse(telaContavel(setOf(Recurso.YT_SHORTS), yt, Tela.YT_SEGURA))
        assertFalse(telaContavel(setOf(Recurso.IG_REELS), yt, Tela.YT_SHORTS_PLAYER))
        assertTrue(telaContavel(setOf(Recurso.IG_REELS), ig, Tela.IG_REELS_ABA))
        assertTrue(telaContavel(setOf(Recurso.IG_REELS), ig, Tela.IG_REELS_VISUALIZADOR))
        assertFalse(telaContavel(setOf(Recurso.IG_REELS), ig, Tela.IG_SEGURA))
        assertTrue(telaContavel(setOf(Recurso.IG_EXPLORAR), ig, Tela.IG_EXPLORAR_GRADE))
        assertTrue(telaContavel(setOf(Recurso.IG_PARA_VOCE), ig, Tela.IG_FEED_PARA_VOCE))
        assertFalse(telaContavel(setOf(Recurso.IG_REELS), ig, Tela.IG_FEED_PARA_VOCE))
        assertFalse(telaContavel(setOf(Recurso.TIKTOK_APP), "com.outro", Tela.DESCONHECIDA))
    }

    // O menu também é IG_FEED_PARA_VOCE e o ID dele é genérico.
    @Test
    fun `RN-25 Para voce conta o feed com logo, nao um menu`() {
        assertFalse(telaContavel(setOf(Recurso.IG_PARA_VOCE), "com.instagram.android", Tela.IG_FEED_PARA_VOCE, temLogo = false))
    }

    /*
     * Uma amostra termina 1 ms antes da meia-noite. Na amostra que cruza 00:00, o pedaço de antes
     * pertencia ao dia que acabou e some junto com o registro dele.
     */
    @Test
    fun `RN-26 sessao de 23h58 a 00h03 conta 2 min no dia 1 e 3 no dia 2`() {
        val instantes = (0L..115_000L step 5_000L) + 119_999L + (124_999L..299_999L step 5_000L) + 300_000L
        var tempo = EstadoTempo()
        var base: Long? = null
        var dia1 = 0L
        instantes.forEach { t ->
            val (novo, b) = amostrar(tempo, dataLocal(T2358 + t, 0), base, true, t)
            tempo = novo
            base = b
            if (t == 119_999L) dia1 = consumoHoje(tempo, DIA)
        }
        assertEquals(119_999, dia1)
        assertEquals(DIA + 1, tempo.consumoDia)
        assertEquals(3 * MINUTO_MS, consumoHoje(tempo, DIA + 1))
    }

    @Test
    fun `RN-26 amostra que cruza a meia-noite da ao novo dia so o que veio depois`() {
        val antes = EstadoTempo(tma = 100, consumoDia = DIA, consumoMs = 60_000)
        val depois = registrarConsumo(antes, meioDia(DIA + 1, 2_000), 5_000)
        assertEquals(antes.copy(consumoDia = DIA + 1, consumoMs = 2_000, ultimoZeramentoTma = 100), depois)
    }

    @Test
    fun `RN-26 limite esgotado as 23h50 libera as 00h00 sem amostra`() {
        val cheio = EstadoTempo(consumoDia = DIA, consumoMs = 5 * MINUTO_MS)
        val meiaNoite = T2358 + 2 * MINUTO_MS
        assertTrue(vale(cheio, T2358 - 8 * MINUTO_MS))
        assertTrue(vale(cheio, meiaNoite - 1))
        assertFalse(vale(cheio, meiaNoite))
    }

    @Test
    fun `RN-30a suspeito so zera o limite depois de 20 h de TMA`() {
        val base = EstadoTempo(consumoDia = DIA, consumoMs = 5 * MINUTO_MS, suspeitoAteTma = 48 * HORA_MS)
        val cedo = base.copy(tma = 20 * HORA_MS - 1)
        val tarde = base.copy(tma = 20 * HORA_MS)
        assertEquals(5 * MINUTO_MS, consumoHoje(cedo, DIA + 1))
        assertEquals(0, consumoHoje(tarde, DIA + 1))
        // Sem zerar, soma no registro que existe.
        val somado = registrarConsumo(cedo, meioDia(DIA + 1), 5_000)
        assertEquals(DIA to 5 * MINUTO_MS + 5_000, somado.consumoDia to somado.consumoMs)
    }

    @Test
    fun `RN-31 data que volta nao zera e continua somando`() {
        val antes = EstadoTempo(consumoDia = DIA, consumoMs = 60_000)
        assertEquals(60_000, consumoHoje(antes, DIA - 1))
        val somado = registrarConsumo(antes, meioDia(DIA - 1), 5_000)
        assertEquals(DIA to 65_000L, somado.consumoDia to somado.consumoMs)
        assertEquals(0, consumoHoje(somado, DIA + 1))
    }
}

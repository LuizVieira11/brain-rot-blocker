package com.luizvieira11.brainrotblocker.deteccao

import com.luizvieira11.brainrotblocker.regras.Acao
import com.luizvieira11.brainrotblocker.regras.EstadoSaida
import com.luizvieira11.brainrotblocker.regras.Recurso
import com.luizvieira11.brainrotblocker.regras.decidir
import com.luizvieira11.brainrotblocker.regras.leituraVale
import com.luizvieira11.brainrotblocker.regras.resolverSaida
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private const val VISUALIZADOR_PAGER = "androidx.viewpager.widget.ViewPager"

class UmVideoPorVezTest {

    private val voltar = Acao.Voltar(Recurso.IG_REELS)

    /** Espelha o serviço: a troca só é consumida por uma leitura que vale, começada depois dela. */
    private class Servico {
        private var video = EstadoVideo()
        private var saida = EstadoSaida()
        private var ultimaValidaMs: Long? = null

        fun evento(classe: String?, deltaY: Int, agoraMs: Long) {
            if (trocaDeVideo(classe, deltaY)) video = video.copy(trocaMs = agoraMs)
        }

        /** Devolve null se a leitura é descartada (RN-06). */
        fun ler(tela: Tela, inicioMs: Long): Acao? {
            if (!leituraVale(inicioMs, saida.ultimaAcaoMs)) return null
            video = lerVideo(vencerTrocado(video, inicioMs, ultimaValidaMs), tela, inicioMs)
            ultimaValidaMs = inicioMs
            val acao = decidir(setOf(Recurso.IG_REELS), "com.instagram.android", tela, video.trocado)
            val (feita, novo) = resolverSaida(saida, acao, inicioMs)
            saida = novo
            return feita
        }
    }

    @Test
    fun `RN-09 abrir o video nao e troca`() {
        assertFalse(trocaDeVideo(VISUALIZADOR_PAGER, 0))
    }

    @Test
    fun `RN-09 passar para frente ou para tras e troca`() {
        assertTrue(trocaDeVideo(VISUALIZADOR_PAGER, 879))
        assertTrue(trocaDeVideo(VISUALIZADOR_PAGER, -879))
    }

    // A sonda mostrou que o arrasto que volta ao lugar também emite rolagem vertical.
    @Test
    fun `RN-09 arrasto parcial conta como troca`() {
        assertTrue(trocaDeVideo(VISUALIZADOR_PAGER, -7))
    }

    @Test
    fun `RN-09 rolagem de lista ou classe nula nao e troca`() {
        assertFalse(trocaDeVideo("androidx.recyclerview.widget.RecyclerView", 500))
        assertFalse(trocaDeVideo("android.view.View", -1))
        assertFalse(trocaDeVideo(null, 500))
    }

    @Test
    fun `RN-09 o primeiro video e liberado e a troca fica bloqueada no mesmo visualizador`() {
        val primeiro = videoTrocado(false, Tela.IG_REELS_VISUALIZADOR, false)
        assertFalse(primeiro)
        val trocado = videoTrocado(primeiro, Tela.IG_REELS_VISUALIZADOR, true)
        assertTrue(trocado)
        assertTrue(videoTrocado(trocado, Tela.IG_REELS_VISUALIZADOR, false))
    }

    @Test
    fun `RN-09 sair do visualizador zera a troca`() {
        listOf(Tela.IG_SEGURA, Tela.DESCONHECIDA, Tela.YT_SEGURA, Tela.IG_REELS_ABA).forEach {
            assertFalse(videoTrocado(true, it, false), it.name)
            assertFalse(videoTrocado(false, it, true), it.name)
        }
    }

    @Test
    fun `RN-09 abrir outro ou o mesmo video depois de sair libera de novo`() {
        val servico = Servico()
        servico.evento(VISUALIZADOR_PAGER, 879, -1)
        assertEquals(voltar, servico.ler(Tela.IG_REELS_VISUALIZADOR, 0))
        assertEquals(Acao.Nenhuma, servico.ler(Tela.DESCONHECIDA, 400))
        assertEquals(Acao.Nenhuma, servico.ler(Tela.IG_REELS_VISUALIZADOR, 3000))
    }

    // A troca feita fora do visualizador não pode esperar pelo próximo vídeo aberto.
    @Test
    fun `RN-09 troca pendente nao vaza para o proximo video aberto`() {
        val servico = Servico()
        servico.evento(VISUALIZADOR_PAGER, 879, -1)
        assertEquals(Acao.Nenhuma, servico.ler(Tela.DESCONHECIDA, 0))
        assertEquals(Acao.Nenhuma, servico.ler(Tela.IG_REELS_VISUALIZADOR, 1000))
    }

    // Com os comentários abertos o visualizador continua o mesmo e a lista não é o pager.
    @Test
    fun `RN-09 comentarios sobre o primeiro video nao bloqueiam`() {
        val servico = Servico()
        servico.evento("android.view.View", -1, -1)
        assertEquals(Acao.Nenhuma, servico.ler(Tela.IG_REELS_VISUALIZADOR, 0))
    }

    @Test
    fun `RN-09 RN-06 um gesto com varios eventos da um so voltar`() {
        val servico = Servico()
        servico.evento(VISUALIZADOR_PAGER, 879, -1)
        assertEquals(voltar, servico.ler(Tela.IG_REELS_VISUALIZADOR, 0))
        servico.evento(VISUALIZADOR_PAGER, 879, 50)
        assertEquals(null, servico.ler(Tela.IG_REELS_VISUALIZADOR, 100))
        assertEquals(Acao.Nenhuma, servico.ler(Tela.DESCONHECIDA, 400))
        assertEquals(Acao.Nenhuma, servico.ler(Tela.DESCONHECIDA, 600))
    }

    @Test
    fun `RN-09 RN-06 voltar que nao sai do visualizador escala para o inicio`() {
        val servico = Servico()
        servico.evento(VISUALIZADOR_PAGER, 879, -1)
        assertEquals(
            listOf(voltar, voltar, Acao.Inicio(Recurso.IG_REELS)),
            listOf(0L, 400L, 800L).map { servico.ler(Tela.IG_REELS_VISUALIZADOR, it) },
        )
    }

    // Sem leitura no meio (raiz nula, evento no mesmo ms), a troca não pode esperar para sempre.
    @Test
    fun `RN-09 troca esquecida por horas nao bloqueia o proximo video aberto`() {
        val servico = Servico()
        servico.evento(VISUALIZADOR_PAGER, 879, 0)
        assertEquals(Acao.Nenhuma, servico.ler(Tela.IG_REELS_VISUALIZADOR, 3_600_000))
    }

    // A releitura depois do voltar pode pegar raiz nula e nenhum outro evento chegar.
    @Test
    fun `RN-09 voltar seguido de silencio nao prende a troca no proximo video`() {
        val servico = Servico()
        servico.evento(VISUALIZADOR_PAGER, 879, -1)
        assertEquals(voltar, servico.ler(Tela.IG_REELS_VISUALIZADOR, 0))
        assertEquals(Acao.Nenhuma, servico.ler(Tela.IG_REELS_VISUALIZADOR, 3_600_000))
    }

    @Test
    fun `RN-09 troca depois de assistir muito tempo sem eventos ainda volta`() {
        val servico = Servico()
        assertEquals(Acao.Nenhuma, servico.ler(Tela.IG_REELS_VISUALIZADOR, 0))
        servico.evento(VISUALIZADOR_PAGER, 879, 60_000)
        assertEquals(voltar, servico.ler(Tela.IG_REELS_VISUALIZADOR, 60_100))
    }
}

/** RN-09: regressão da corrida entre uma leitura lenta e o deslize. */
class UmVideoPorVezCorridaTest {

    @Test
    fun `RN-09 leitura iniciada antes do deslize e vendo a tela antiga nao perde a troca`() {
        // Leitura começa no feed aos 500; o deslize chega aos 1000; ela termina depois.
        val antiga = lerVideo(EstadoVideo(trocaMs = 1000), Tela.IG_SEGURA, 500)
        assertEquals(EstadoVideo(trocaMs = 1000), antiga)
        assertEquals(EstadoVideo(trocado = true), lerVideo(antiga, Tela.IG_REELS_VISUALIZADOR, 1250))
    }

    @Test
    fun `RN-09 leitura iniciada antes do deslize nao o consome mesmo no visualizador`() {
        val antiga = lerVideo(EstadoVideo(trocaMs = 1000), Tela.IG_REELS_VISUALIZADOR, 1000)
        assertEquals(EstadoVideo(trocaMs = 1000), antiga)
    }

    @Test
    fun `RN-09 troca adiada e descartada se a proxima leitura ja esta fora do visualizador`() {
        val antiga = lerVideo(EstadoVideo(trocaMs = 1000), Tela.IG_REELS_VISUALIZADOR, 500)
        // A próxima leitura começa depois da troca, já fora do visualizador, e a descarta.
        val fora = lerVideo(antiga, Tela.IG_SEGURA, 1250)
        assertEquals(EstadoVideo(), fora)
        assertEquals(EstadoVideo(), lerVideo(fora, Tela.IG_REELS_VISUALIZADOR, 3000))
    }

    @Test
    fun `RN-09 troca pendente vale ate o prazo e vence depois dele`() {
        val pendente = EstadoVideo(trocaMs = 0)
        assertEquals(EstadoVideo(trocado = true), lerVideo(pendente, Tela.IG_REELS_VISUALIZADOR, PRAZO_TROCA_MS))
        assertEquals(EstadoVideo(), lerVideo(pendente, Tela.IG_REELS_VISUALIZADOR, PRAZO_TROCA_MS + 1))
    }

    @Test
    fun `RN-09 trocado vale ate o prazo sem leitura e vence depois`() {
        val trocado = EstadoVideo(trocado = true)
        assertEquals(trocado, vencerTrocado(trocado, PRAZO_TROCA_MS, 0))
        assertEquals(EstadoVideo(), vencerTrocado(trocado, PRAZO_TROCA_MS + 1, 0))
        assertEquals(trocado, vencerTrocado(trocado, 3_600_000, null))
    }
}

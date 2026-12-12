package com.luizvieira11.brainrotblocker.deteccao

const val CLASSE_PAGER_VIDEO = "androidx.viewpager.widget.ViewPager"

/** RN-09. Abrir o vídeo emite deltaY 0 e as abas são pagers horizontais; o arrasto parcial também conta. */
fun trocaDeVideo(classe: String?, deltaY: Int): Boolean = classe == CLASSE_PAGER_VIDEO && deltaY != 0

/** RN-09. A troca vale enquanto a pessoa está no visualizador; qualquer outra tela zera. */
fun videoTrocado(antes: Boolean, tela: Tela, trocouAgora: Boolean): Boolean =
    tela == Tela.IG_REELS_VISUALIZADOR && (antes || trocouAgora)

// shortcut: prazo fixo maior que a leitura a frio (~3 s) + JANELA_EVENTOS_MS; rever se a sonda medir fila maior.
const val PRAZO_TROCA_MS = 5_000L

/** RN-09. `trocaMs` é a última troca ainda não vista por uma leitura. */
data class EstadoVideo(val trocaMs: Long? = null, val trocado: Boolean = false)

/** RN-09. Leitura começada antes da troca pode ter visto a tela antiga: deixa a troca para a próxima. */
fun lerVideo(estado: EstadoVideo, tela: Tela, inicioLeituraMs: Long): EstadoVideo {
    val troca = estado.trocaMs?.takeIf { inicioLeituraMs - it <= PRAZO_TROCA_MS }
    val vista = troca != null && troca < inicioLeituraMs
    return EstadoVideo(troca.takeUnless { vista }, videoTrocado(estado.trocado, tela, vista))
}

/** RN-09. Sem leitura válida há mais que o prazo, o que se sabia do visualizador já não vale. */
fun vencerTrocado(estado: EstadoVideo, inicioLeituraMs: Long, ultimaLeituraValidaMs: Long?): EstadoVideo =
    if (ultimaLeituraValidaMs != null && inicioLeituraMs - ultimaLeituraValidaMs > PRAZO_TROCA_MS) {
        estado.copy(trocado = false)
    } else {
        estado
    }

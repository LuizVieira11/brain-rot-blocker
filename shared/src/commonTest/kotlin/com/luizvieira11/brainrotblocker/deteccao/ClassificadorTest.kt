package com.luizvieira11.brainrotblocker.deteccao

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeSource

class ClassificadorTest {

    private val youtube = "com.google.android.youtube"

    private fun no(viewId: String? = null, pacote: String = youtube, filhos: List<NoTela> = emptyList()) =
        NoTela(pacote, "android.view.View", viewId, null, null, false, false, filhos)

    @Test
    fun `RN-05 arvore de outro app e desconhecida`() {
        val raiz = no(ASSINATURAS_PLAYER_SHORTS.first(), pacote = "com.android.chrome")
        assertEquals(Tela.DESCONHECIDA, classificar(raiz))
    }

    @Test
    fun `RN-05 YouTube sem assinatura e desconhecido`() {
        assertEquals(Tela.DESCONHECIDA, classificar(no(filhos = listOf(no("$youtube:id/outro")))))
    }

    @Test
    fun `RN-05 assinatura num no profundo e achada`() {
        var player = no(ASSINATURAS_PLAYER_SHORTS.first())
        var segura = no(ASSINATURAS_YT_SEGURA.first())
        repeat(30) {
            player = no(filhos = listOf(player))
            segura = no(filhos = listOf(segura))
        }
        assertEquals(Tela.YT_SHORTS_PLAYER, classificar(player))
        assertEquals(Tela.YT_SEGURA, classificar(segura))
        // O player vence quando os dois estão na árvore.
        assertEquals(Tela.YT_SHORTS_PLAYER, classificar(no(filhos = listOf(segura, player))))
    }

    @Test
    fun `RN-12 arvore de 2000 nos classifica em menos de 20 ms`() {
        fun arvore(ultimoId: String?): NoTela {
            val galhos = List(19) { no(filhos = List(99) { no("$youtube:id/item") }) }
            val ultimo = no(filhos = List(97) { no("$youtube:id/item") } + no(ultimoId))
            return no(filhos = galhos + ultimo)
        }
        fun contar(no: NoTela): Int = 1 + no.filhos.sumOf(::contar)

        listOf(arvore(ASSINATURAS_PLAYER_SHORTS.firstOrNull()), arvore(null)).forEach { raiz ->
            assertEquals(2000, contar(raiz))
            repeat(3) { classificar(raiz) }
            val mediana = List(10) { TimeSource.Monotonic.markNow().also { classificar(raiz) }.elapsedNow() }.sorted()[5]
            assertTrue(mediana < 20.milliseconds, "$mediana")
        }
    }

    private val instagram = "com.instagram.android"
    private val abaReels = "$instagram:id/clips_tab"

    private fun noIg(viewId: String? = null, selecionado: Boolean = false, filhos: List<NoTela> = emptyList()) =
        NoTela(instagram, "android.view.View", viewId, null, null, selecionado, false, filhos)

    @Test
    fun `RN-08 aba Reels selecionada e IG_REELS_ABA`() {
        var raiz = noIg(abaReels, selecionado = true)
        repeat(30) { raiz = noIg(filhos = listOf(raiz)) }
        assertEquals(Tela.IG_REELS_ABA, classificar(raiz))
    }

    @Test
    fun `RN-08 barra de abas sem Reels selecionado e IG_SEGURA`() {
        val barra = noIg(filhos = listOf(noIg("$instagram:id/feed_tab", selecionado = true), noIg(abaReels)))
        assertEquals(Tela.IG_SEGURA, classificar(barra))
    }

    @Test
    fun `RN-08 Instagram sem assinatura e desconhecido`() {
        assertEquals(Tela.DESCONHECIDA, classificar(noIg()))
        assertEquals(Tela.DESCONHECIDA, classificar(noIg("$instagram:id/outro", selecionado = true)))
    }

    @Test
    fun `RN-08 ID do Instagram em outro pacote e desconhecido`() {
        val raiz = NoTela(youtube, "android.view.View", abaReels, null, null, true, false, emptyList())
        assertEquals(Tela.DESCONHECIDA, classificar(raiz))
    }

    @Test
    fun `RN-05 ID do YouTube no pacote do Instagram e desconhecido`() {
        (ASSINATURAS_PLAYER_SHORTS + ASSINATURAS_YT_SEGURA).forEach {
            assertEquals(Tela.DESCONHECIDA, classificar(noIg(it, selecionado = true)), it)
        }
    }

    @Test
    fun `RN-12 so busca os IDs do proprio app`() {
        assertEquals(ASSINATURAS_PLAYER_SHORTS + ASSINATURAS_YT_SEGURA, idsClassificador(youtube))
        assertEquals(setOf(abaReels, "$instagram:id/clips_viewer_view_pager"), idsClassificador(instagram))
        assertEquals(emptySet(), idsClassificador("com.android.chrome"))
        assertEquals(emptySet(), idsClassificador("com.zhiliaoapp.musically"))
    }

    @Test
    fun `RN-12 para de consultar no primeiro ID que bloqueia`() {
        val consultados = mutableListOf<String>()
        val tela = classificarPorIds(youtube) { consultados += it; false }
        assertEquals(Tela.YT_SHORTS_PLAYER, tela)
        assertEquals(ASSINATURAS_PLAYER_SHORTS.toList(), consultados)
    }

    @Test
    fun `RN-12 sem ID que bloqueia consulta todos`() {
        val consultados = mutableListOf<String>()
        val tela = classificarPorIds(youtube) { consultados += it; if (it in ASSINATURAS_YT_SEGURA) false else null }
        assertEquals(Tela.YT_SEGURA, tela)
        assertEquals(idsClassificador(youtube).toList(), consultados)
    }

    @Test
    fun `RN-08 consulta da aba Reels usa a selecao`() {
        assertEquals(Tela.IG_REELS_ABA, classificarPorIds(instagram) { true })
        assertEquals(Tela.IG_SEGURA, classificarPorIds(instagram) { false })
        assertEquals(Tela.DESCONHECIDA, classificarPorIds(instagram) { null })
    }

    private val pager = "$instagram:id/clips_viewer_view_pager"

    @Test
    fun `RN-09 pager sem barra de abas e o visualizador`() {
        var raiz = noIg(pager)
        repeat(30) { raiz = noIg(filhos = listOf(raiz)) }
        assertEquals(Tela.IG_REELS_VISUALIZADOR, classificar(raiz))
    }

    @Test
    fun `RN-08 RN-09 aba Reels com pager continua sendo a aba`() {
        val raiz = noIg(filhos = listOf(noIg(pager), noIg(abaReels, selecionado = true)))
        assertEquals(Tela.IG_REELS_ABA, classificar(raiz))
    }

    @Test
    fun `RN-09 barra de abas vence o pager`() {
        val raiz = noIg(filhos = listOf(noIg(pager), noIg(abaReels)))
        assertEquals(Tela.IG_SEGURA, classificar(raiz))
    }

    @Test
    fun `RN-09 consulta por ID acha o visualizador`() {
        assertEquals(Tela.IG_REELS_VISUALIZADOR, classificarPorIds(instagram) { if (it == pager) false else null })
    }

    @Test
    fun `RN-09 ID do pager em outro pacote e desconhecido`() {
        val raiz = NoTela(youtube, "android.view.View", pager, null, null, false, false, emptyList())
        assertEquals(Tela.DESCONHECIDA, classificar(raiz))
    }

    @Test
    fun `RN-14 build release nunca exporta a arvore`() {
        assertFalse(exportaArvore(debug = false, chaveLigada = true))
        assertFalse(exportaArvore(debug = true, chaveLigada = false))
        assertFalse(exportaArvore(debug = false, chaveLigada = false))
        assertTrue(exportaArvore(debug = true, chaveLigada = true))
    }
}

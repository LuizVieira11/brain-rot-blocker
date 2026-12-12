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

    @Test
    fun `RN-14 build release nunca exporta a arvore`() {
        assertFalse(exportaArvore(debug = false, chaveLigada = true))
        assertFalse(exportaArvore(debug = true, chaveLigada = false))
        assertFalse(exportaArvore(debug = false, chaveLigada = false))
        assertTrue(exportaArvore(debug = true, chaveLigada = true))
    }
}

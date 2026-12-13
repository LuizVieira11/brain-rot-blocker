package com.luizvieira11.brainrotblocker.deteccao

import com.luizvieira11.brainrotblocker.regras.Recurso
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

private const val PASTA = "instagram/458.0.0.58.163"

/** RN-10 e RN-11 nas fixtures reais. */
class ClassificadorExplorarTest {

    private val instagram = "com.instagram.android"
    private val explorar = setOf(Recurso.IG_EXPLORAR)
    private val paraVoce = setOf(Recurso.IG_PARA_VOCE)
    private val ambos = explorar + paraVoce

    private val fixtures = File("src/androidHostTest/resources/fixtures/$PASTA")
        .listFiles { f -> f.extension == "xml" }.orEmpty().map { it.nameWithoutExtension }

    private fun ler(nome: String) = lerFixture(nome, PASTA)

    @Test
    fun `RN-10 grade no topo e rolada so com o Explorar ligado`() {
        listOf("explorar", "explorar-rolado").forEach {
            assertEquals(Tela.IG_EXPLORAR_GRADE, classificar(ler(it), explorar), it)
            assertEquals(Tela.IG_SEGURA, classificar(ler(it), paraVoce), it)
            assertEquals(Tela.IG_SEGURA, classificar(ler(it)), it)
        }
    }

    @Test
    fun `RN-11 feed com logo e menu so com o Para voce ligado`() {
        listOf("feed-reel", "feed-menu").forEach {
            assertEquals(Tela.IG_FEED_PARA_VOCE, classificar(ler(it), paraVoce), it)
        }
        assertEquals(Tela.IG_SEGURA, classificar(ler("feed-reel"), explorar))
        assertEquals(Tela.DESCONHECIDA, classificar(ler("feed-menu")))
    }

    @Test
    fun `RN-10 RN-11 nenhuma outra tela casa com grade ou feed`() {
        val esperadas = mapOf(
            "explorar" to Tela.IG_EXPLORAR_GRADE,
            "explorar-rolado" to Tela.IG_EXPLORAR_GRADE,
            "feed-reel" to Tela.IG_FEED_PARA_VOCE,
            "feed-menu" to Tela.IG_FEED_PARA_VOCE,
        )
        fixtures.forEach {
            val raiz = ler(it)
            assertEquals(esperadas[it] ?: classificar(raiz), classificar(raiz, ambos), it)
        }
    }

    @Test
    fun `RN-08 aba Reels vence Explorar e Para voce`() {
        assertEquals(Tela.IG_REELS_ABA, classificar(ler("aba-reels"), ambos))
    }

    @Test
    fun `RN-12 IDs novos so sao consultados com o recurso ligado`() {
        val base = idsClassificador(instagram)
        assertEquals(base + setOf(IG_ABA_BUSCA, IG_GRADE, IG_CAMPO_BUSCA), idsClassificador(instagram, explorar))
        assertEquals(base + setOf(IG_ITEM_MENU, IG_LOGO), idsClassificador(instagram, paraVoce))
        assertEquals(emptySet(), idsClassificador("com.android.chrome", ambos))
        assertEquals(idsClassificador("com.google.android.youtube"), idsClassificador("com.google.android.youtube", ambos))
    }

    @Test
    fun `RN-10 ID da grade em outro pacote e desconhecido`() {
        val nos = listOf(IG_ABA_BUSCA, IG_GRADE, IG_LOGO, IG_ITEM_MENU).map {
            NoTela("com.android.chrome", "", it, null, null, true, false, emptyList())
        }
        val raiz = NoTela("com.android.chrome", "", null, null, null, false, false, nos)
        assertEquals(Tela.DESCONHECIDA, classificar(raiz, ambos))
    }

    @Test
    fun `RN-12 com Explorar e Para voce a arvore podada e a consulta por ID concordam`() {
        fixtures.forEach {
            val raiz = ler(it)
            val presentes = ids(raiz)
            val marcados = selecionados(raiz)
            val alvos = idsClassificador(raiz.pacote, ambos)
            val podada = arvorePodada(raiz.pacote, presentes intersect alvos, marcados intersect alvos)
            assertEquals(classificar(raiz, ambos), classificar(podada, ambos), it)
            val consulta = classificarPorIds(raiz.pacote, ambos) { id -> (id in marcados).takeIf { id in presentes } }
            assertEquals(classificar(raiz, ambos), consulta, it)
        }
    }

    // Na aba Reels a consulta para cedo; o Explorar precisa saber que a aba de busca saiu da seleção.
    @Test
    fun `RN-10 a aba de busca e consultada antes de a aba Reels encerrar a consulta`() {
        val consultados = mutableListOf<String>()
        classificarPorIds(instagram, explorar) { consultados += it; true }
        assertEquals(true, IG_ABA_BUSCA in consultados, "$consultados")
    }
}

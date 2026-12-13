package com.luizvieira11.brainrotblocker.deteccao

import com.luizvieira11.brainrotblocker.regras.Acao
import com.luizvieira11.brainrotblocker.regras.Recurso
import com.luizvieira11.brainrotblocker.regras.decidir
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val PASTA = "instagram/458.0.0.58.163"

/** Fixtures reais do Instagram 458.0.0.58.163, sem textos. */
class ClassificadorInstagramTest {

    private val fixtures = listOf(
        "aba-reels", "feed-reel", "direct", "perfil", "stories",
        "explorar", "busca", "visualizador-explorar", "visualizador-feed", "visualizador-comentarios",
        "explorar-rolado", "feed-menu", "feed-seguindo", "perfil-busca", "direct-conversa",
    )

    private fun ler(nome: String) = lerFixture(nome, PASTA)

    /** Eventos de rolagem da sonda: `classe fonte dy dx de ate n`. */
    private fun trocas(cenario: String): Int =
        File("src/androidHostTest/resources/fixtures/$PASTA/eventos/$cenario.txt").readLines()
            .map { it.split(' ') }
            .count { trocaDeVideo(it[0], it[2].toInt()) }

    @Test
    fun `RN-09 visualizadores do Explorar e do feed sao reconhecidos e voltam na troca`() {
        listOf("visualizador-explorar", "visualizador-feed").forEach {
            val raiz = ler(it)
            assertEquals(Tela.IG_REELS_VISUALIZADOR, classificar(raiz), it)
            assertEquals(
                Acao.Voltar(Recurso.IG_REELS),
                decidir(setOf(Recurso.IG_REELS), raiz.pacote, classificar(raiz), videoTrocado = true),
                it,
            )
        }
    }

    @Test
    fun `RN-09 comentarios abertos sobre o primeiro video seguem liberados`() {
        assertEquals(Tela.IG_REELS_VISUALIZADOR, classificar(ler("visualizador-comentarios")))
        assertEquals(Acao.Nenhuma, acaoNa("visualizador-comentarios"))
    }

    @Test
    fun `RN-09 passagens reais de video sao trocas`() {
        listOf("passagem-explorar", "passagem-feed", "arrasto-parcial").forEach {
            assertTrue(trocas(it) >= 1, it)
        }
    }

    @Test
    fun `RN-09 abrir comentarios compartilhar abas e feed nao sao trocas`() {
        listOf("abertura", "comentarios", "compartilhar", "abas-perfil", "feed").forEach {
            assertEquals(0, trocas(it), it)
        }
    }

    private fun acaoNa(fixture: String): Acao {
        val raiz = ler(fixture)
        return decidir(setOf(Recurso.IG_REELS), raiz.pacote, classificar(raiz))
    }

    @Test
    fun `RN-08 aba Reels volta`() {
        assertEquals(Tela.IG_REELS_ABA, classificar(ler("aba-reels")))
        assertEquals(Acao.Voltar(Recurso.IG_REELS), acaoNa("aba-reels"))
    }

    @Test
    fun `RN-08 feed com Reel tocando segue liberado`() {
        assertEquals(Acao.Nenhuma, acaoNa("feed-reel"))
    }

    @Test
    fun `RN-08 visualizador vindo do Explorar segue liberado (RN-09 e Etapa 4)`() {
        assertEquals(Acao.Nenhuma, acaoNa("visualizador-explorar"))
    }

    @Test
    fun `RN-08 visualizador vindo do feed segue liberado (RN-09 e Etapa 4)`() {
        assertEquals(Acao.Nenhuma, acaoNa("visualizador-feed"))
    }

    @Test
    fun `RN-08 feed Direct perfil stories explorar e busca seguem liberados`() {
        listOf("feed-reel", "direct", "perfil", "stories", "explorar", "busca").forEach {
            assertEquals(Acao.Nenhuma, acaoNa(it), it)
        }
        assertEquals(Tela.IG_SEGURA, classificar(ler("perfil")))
    }

    @Test
    fun `RN-12 arvore podada classifica igual a arvore inteira`() {
        fixtures.forEach {
            val raiz = ler(it)
            val alvos = idsClassificador(raiz.pacote)
            val podada = arvorePodada(raiz.pacote, ids(raiz) intersect alvos, selecionados(raiz) intersect alvos)
            assertEquals(classificar(raiz), classificar(podada), it)
        }
    }

    @Test
    fun `RN-12 consulta por ID classifica igual a arvore inteira`() {
        fixtures.forEach {
            val raiz = ler(it)
            val presentes = ids(raiz)
            val marcados = selecionados(raiz)
            assertEquals(classificar(raiz), classificarPorIds(raiz.pacote) { id -> (id in marcados).takeIf { id in presentes } }, it)
        }
    }

    @Test
    fun `RN-14 fixtures do Instagram nao tem texto nem descricao`() {
        val arquivos = File("src/androidHostTest/resources/fixtures/$PASTA").listFiles { f -> f.extension == "xml" }
        assertEquals(fixtures.sorted(), arquivos.orEmpty().map { it.nameWithoutExtension }.sorted())
        val dica = Regex("""hint=("[^"]+"|'[^']+')""")
        fun limpa(no: NoTela): Boolean = no.texto == null && no.descricao == null && no.filhos.all(::limpa)
        val sujas = arquivos.orEmpty().filter { !limpa(ler(it.nameWithoutExtension)) || dica in it.readText() }
        assertEquals(emptyList(), sujas.map { it.name }.sorted())
    }
}

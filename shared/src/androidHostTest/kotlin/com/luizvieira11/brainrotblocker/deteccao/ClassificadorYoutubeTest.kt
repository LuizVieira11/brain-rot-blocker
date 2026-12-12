package com.luizvieira11.brainrotblocker.deteccao

import com.luizvieira11.brainrotblocker.regras.Acao
import com.luizvieira11.brainrotblocker.regras.EstadoSaida
import com.luizvieira11.brainrotblocker.regras.RECURSOS_FIXOS
import com.luizvieira11.brainrotblocker.regras.Recurso
import com.luizvieira11.brainrotblocker.regras.decidir
import com.luizvieira11.brainrotblocker.regras.encerraProcesso
import com.luizvieira11.brainrotblocker.regras.resolverSaida
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Fixtures reais do YouTube 21.18.164, sem textos. */
class ClassificadorYoutubeTest {

    private fun acaoNa(fixture: String): Acao {
        val raiz = lerFixture(fixture)
        return decidir(RECURSOS_FIXOS, raiz.pacote, classificar(raiz))
    }

    private fun ehPlayer(fixture: String) {
        assertEquals(Tela.YT_SHORTS_PLAYER, classificar(lerFixture(fixture)), fixture)
        assertEquals(Acao.Voltar(Recurso.YT_SHORTS), acaoNa(fixture), fixture)
    }

    @Test
    fun `RN-05 Short pela aba Shorts volta`() = ehPlayer("shorts-aba")

    @Test
    fun `RN-05 Short do feed volta`() = ehPlayer("shorts-feed")

    @Test
    fun `RN-05 Short da busca volta`() = ehPlayer("shorts-busca")

    @Test
    fun `RN-05 Short por link volta`() = ehPlayer("shorts-link")

    @Test
    fun `RN-05 inicio busca e video longo seguem liberados`() {
        listOf("inicio", "busca", "video", "busca-sugestoes").forEach {
            assertEquals(Tela.YT_SEGURA, classificar(lerFixture(it)), it)
            assertEquals(Acao.Nenhuma, acaoNa(it), it)
        }
    }

    @Test
    fun `RN-06 Short aberto por link sem tela anterior cai no inicio`() {
        var estado = EstadoSaida()
        val acoes = listOf(0L, 450L, 900L).map { agora ->
            val (acao, novo) = resolverSaida(estado, acaoNa("shorts-link"), agora)
            estado = novo
            acao
        }
        val voltar = Acao.Voltar(Recurso.YT_SHORTS)
        assertEquals(listOf(voltar, voltar, Acao.Inicio(Recurso.YT_SHORTS)), acoes)
        assertFalse(encerraProcesso(acoes.last(), 28))
    }

    @Test
    fun `RN-12 arvore podada classifica igual a arvore inteira`() {
        listOf(
            "shorts-aba", "shorts-feed", "shorts-busca", "shorts-link",
            "inicio", "busca", "video", "busca-sugestoes", "busca-sugestoes-uiautomator",
        ).forEach {
            val raiz = lerFixture(it)
            val podada = arvorePodada(raiz.pacote, ids(raiz) intersect IDS_CLASSIFICADOR)
            assertEquals(classificar(raiz), classificar(podada), it)
        }
    }

    @Test
    fun `RN-12 consulta por ID classifica igual a arvore inteira`() {
        listOf(
            "shorts-aba", "shorts-feed", "shorts-busca", "shorts-link",
            "inicio", "busca", "video", "busca-sugestoes",
        ).forEach {
            val raiz = lerFixture(it)
            val presentes = ids(raiz)
            assertEquals(classificar(raiz), classificarPorIds(raiz.pacote) { id -> false.takeIf { id in presentes } }, it)
        }
    }

    @Test
    fun `RN-14 fixtures nao tem texto nem descricao`() {
        val arquivos = File("src/androidHostTest/resources/fixtures/youtube/21.18.164")
            .listFiles { f -> f.extension == "xml" }
        assertTrue(!arquivos.isNullOrEmpty())
        val dica = Regex("""hint=("[^"]+"|'[^']+')""")
        fun limpa(no: NoTela): Boolean = no.texto == null && no.descricao == null && no.filhos.all(::limpa)
        val sujas = arquivos.filter { !limpa(lerFixture(it.nameWithoutExtension)) || dica in it.readText() }
        assertEquals(emptyList(), sujas.map { it.name }.sorted())
    }

    @Test
    fun `RN-14 exportacao e uiautomator dump tem o mesmo formato`() {
        val exportada = lerFixture("busca-sugestoes")
        val dump = lerFixture("busca-sugestoes-uiautomator")
        assertEquals(contarNos(dump), contarNos(exportada))
        assertEquals(ids(dump), ids(exportada))
        assertEquals(classificar(dump), classificar(exportada))
    }
}

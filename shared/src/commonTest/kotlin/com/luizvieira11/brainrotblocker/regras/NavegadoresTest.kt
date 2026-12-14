package com.luizvieira11.brainrotblocker.regras

import com.luizvieira11.brainrotblocker.deteccao.Tela
import com.luizvieira11.brainrotblocker.deteccao.filtroDePacotes
import com.luizvieira11.brainrotblocker.deteccao.idsClassificador
import com.luizvieira11.brainrotblocker.sites.EstadoDns
import com.luizvieira11.brainrotblocker.sites.EstadoSites
import com.luizvieira11.brainrotblocker.sites.observarDns
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class NavegadoresTest {

    private val chrome = "com.android.chrome"
    private val lista = setOf(chrome, "org.mozilla.firefox")
    private val funcionando = EstadoSites(jaFuncionou = true)
    private val caido = funcionando.copy(desligadoPorFora = true)
    private val inicio = Acao.Inicio(Alvo.Navegador)

    private fun ativa(
        temSenha: Boolean = true,
        metodo: MetodoSites = MetodoSites.DNS_PRIVADO,
        sites: EstadoSites = caido,
    ) = navegadoresBloqueados(temSenha, metodo, sites)

    private fun ler(
        estado: EstadoServico,
        pacote: String,
        agoraMs: Long,
        vigente: Boolean = true,
        ativa: Boolean = ativa(),
    ) = passo(
        estado, setOf(Recurso.YT_SHORTS), ModoExplorar.SO_BUSCA, pacote, Tela.DESCONHECIDA, emptyMap(), false,
        agoraMs, agoraMs, vigente, acaoNavegador(pacote, lista, ativa),
    )

    @Test
    fun `RN-58 com senha e filtro que ja funcionou desligado o navegador vai ao inicio`() {
        assertTrue(ativa())
        assertEquals(inicio, ler(EstadoServico(), chrome, 1_000).first)
    }

    @Test
    fun `RN-58 sem senha, metodo NENHUM, nunca funcionou ou SEM_REDE inicial nao bloqueia`() {
        assertTrue(ativa())
        assertFalse(ativa(temSenha = false))
        assertFalse(ativa(metodo = MetodoSites.NENHUM))
        assertFalse(ativa(sites = EstadoSites(desligadoPorFora = true)))
        assertFalse(ativa(sites = observarDns(EstadoSites(), EstadoDns.SEM_REDE, 0).first))
        assertEquals(Acao.Nenhuma, ler(EstadoServico(), chrome, 1_000, ativa = false).first)
    }

    @Test
    fun `RN-58 outro app nao e navegador`() {
        assertEquals(inicio, acaoNavegador(chrome, lista, true))
        assertEquals(Acao.Nenhuma, acaoNavegador("com.android.settings", lista, true))
        assertEquals(Acao.Nenhuma, ler(EstadoServico(), "com.android.settings", 1_000).first)
    }

    @Test
    fun `RN-58 religado, metodo trocado ou senha removida termina`() {
        assertTrue(ativa())
        assertFalse(ativa(sites = observarDns(caido, EstadoDns.VERIFICADO, 0).first))
        // Trocar o método zera o estado dos sites.
        assertFalse(ativa(sites = EstadoSites()))
        assertFalse(ativa(metodo = MetodoSites.NENHUM))
        assertFalse(ativa(temSenha = false))
    }

    @Test
    fun `RN-58 RN-54 RN-57 RN-27 fora do horario e durante a pausa o navegador continua bloqueado`() {
        assertEquals(inicio, ler(EstadoServico(), chrome, 1_000, vigente = false).first)
    }

    @Test
    fun `RN-59 a decisao usa so o conjunto recebido`() {
        assertEquals(inicio, acaoNavegador("qualquer.app", setOf("qualquer.app"), true))
        assertEquals(Acao.Nenhuma, acaoNavegador(chrome, emptySet(), true))
    }

    @Test
    fun `RN-06 RN-58 ida ao inicio do navegador respeita a trava de 400 ms`() {
        val (primeira, depois) = ler(EstadoServico(), chrome, 1_000, vigente = false)
        assertEquals(inicio, primeira)
        val (cedo, travado) = ler(depois, chrome, 1_399, vigente = false)
        assertEquals(Acao.Nenhuma, cedo)
        assertEquals(inicio, ler(travado, chrome, 1_400).first)
    }

    @Test
    fun `RN-12 filtro inclui navegadores so com a RN-58 ativa`() {
        val recursos = setOf(Recurso.YT_SHORTS)
        val youtube = "com.google.android.youtube"
        assertEquals(setOf(youtube), filtroDePacotes(recursos, "eu"))
        assertEquals(setOf(youtube) + lista, filtroDePacotes(recursos, "eu", lista))
        assertEquals(lista, filtroDePacotes(emptySet(), "eu", lista))
    }

    @Test
    fun `RN-14 RN-59 navegador nao tem IDs consultados`() {
        assertEquals(emptySet(), idsClassificador(chrome, Recurso.entries.toSet(), true))
    }
}

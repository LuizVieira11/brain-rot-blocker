package com.luizvieira11.brainrotblocker.regras

import com.luizvieira11.brainrotblocker.regras.TipoEvento.ACESSIBILIDADE_DESLIGADA
import com.luizvieira11.brainrotblocker.regras.TipoEvento.ACESSIBILIDADE_RELIGADA
import com.luizvieira11.brainrotblocker.regras.TipoEvento.ADMIN_DESATIVADO
import com.luizvieira11.brainrotblocker.regras.TipoEvento.AJUSTE_HORA
import kotlin.test.Test
import kotlin.test.assertEquals

class HistoricoTest {

    @Test
    fun `RN-46 maximo de 100 eventos o mais antigo sai`() {
        val lista = (1L..101L).fold(emptyList<Evento>()) { lista, i -> registrar(lista, Evento(AJUSTE_HORA, i)) }
        assertEquals((2L..101L).toList(), lista.map { it.quandoEpochMs })
    }

    @Test
    fun `RN-46 ida e volta do texto`() {
        val lista = TipoEvento.entries.mapIndexed { i, tipo -> Evento(tipo, i * 1_000L) }
        assertEquals(lista, historicoDeTexto(historicoParaTexto(lista)))
    }

    @Test
    fun `RN-46 tipo desconhecido e item invalido sao ignorados`() {
        assertEquals(
            listOf(Evento(AJUSTE_HORA, 5)),
            historicoDeTexto("DNS_X:1;AJUSTE_HORA:abc;lixo;;AJUSTE_HORA:5;AJUSTE_HORA:1:2"),
        )
    }

    @Test
    fun `RN-46 Acessibilidade desligada nao repete e religada so depois de desligada`() {
        var lista = registrar(emptyList(), Evento(ACESSIBILIDADE_RELIGADA, 1))
        assertEquals(emptyList(), lista)
        lista = registrar(lista, Evento(ACESSIBILIDADE_DESLIGADA, 2))
        lista = registrar(lista, Evento(ADMIN_DESATIVADO, 3))
        lista = registrar(lista, Evento(ACESSIBILIDADE_DESLIGADA, 4))
        lista = registrar(lista, Evento(ACESSIBILIDADE_RELIGADA, 5))
        lista = registrar(lista, Evento(ACESSIBILIDADE_RELIGADA, 6))
        lista = registrar(lista, Evento(ACESSIBILIDADE_DESLIGADA, 7))
        assertEquals(listOf(2L, 3L, 5L, 7L), lista.map { it.quandoEpochMs })
    }

    @Test
    fun `RN-46 texto vazio e lista vazia`() {
        assertEquals("", historicoParaTexto(emptyList()))
        assertEquals(emptyList(), historicoDeTexto(""))
    }
}

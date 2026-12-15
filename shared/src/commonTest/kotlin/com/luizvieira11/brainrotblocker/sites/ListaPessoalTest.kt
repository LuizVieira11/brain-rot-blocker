package com.luizvieira11.brainrotblocker.sites

import com.luizvieira11.brainrotblocker.regras.ConfigBloqueio
import com.luizvieira11.brainrotblocker.regras.Recurso
import com.luizvieira11.brainrotblocker.regras.configDeMapa
import com.luizvieira11.brainrotblocker.regras.paraMapa
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class ListaPessoalTest {
    @Test
    fun `normaliza caixa espacos ponto final e esquema`() {
        assertEquals("example.com", normalizarDominio("  EXAMPLE.COM.  "))
        assertEquals("sub.example.com", normalizarDominio("https://sub.example.com/caminho?a=1"))
        assertEquals("example.org", normalizarDominio("http://Example.Org:8080/"))
    }

    @Test
    fun `valida dominios validos e rejeita invalidos`() {
        assertTrue(dominioValido("example.com"))
        assertTrue(dominioValido("sub-1.example.co.uk"))
        assertFalse(dominioValido(""))
        assertFalse(dominioValido("localhost"))
        assertFalse(dominioValido("-invalido.com"))
        assertFalse(dominioValido("invalido-.com"))
        assertFalse(dominioValido("espaco aqui.com"))
        assertFalse(dominioValido("123.456"))
    }

    @Test
    fun `RN-55 casa dominio exato e subdominio sem falso positivo`() {
        val lista = listOf("example.com")
        assertTrue(estaNaListaPessoal("example.com", lista))
        assertTrue(estaNaListaPessoal("sub.example.com", lista))
        assertTrue(estaNaListaPessoal("A.B.EXAMPLE.COM.", lista))
        assertFalse(estaNaListaPessoal("notexample.com", lista))
        assertFalse(estaNaListaPessoal("example.com.br", lista))
    }

    @Test
    fun `serializa e desserializa lista pessoal em ConfigBloqueio mantendo retrocompatibilidade`() {
        val semLista = configDeMapa(mapOf("recursos" to ""))
        assertNotNull(semLista)
        assertEquals(emptyList(), semLista.listaPessoal)

        val config = ConfigBloqueio(
            recursos = setOf(Recurso.YT_SHORTS),
            listaPessoal = listOf("example.com", "sub.site.org"),
        )
        val restaurada = configDeMapa(config.paraMapa())
        assertNotNull(restaurada)
        assertEquals(listOf("example.com", "sub.site.org"), restaurada.listaPessoal)
    }
}

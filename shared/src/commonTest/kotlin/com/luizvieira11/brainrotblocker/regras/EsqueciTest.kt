package com.luizvieira11.brainrotblocker.regras

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class EsqueciTest {

    private val senha = EstadoSenha(hash = "h", sal = "s")
    private val iniciada = iniciarEsqueci(senha, 1_000)
    private val fim = 1_000 + ESQUECI_MS

    @Test
    fun `RN-44 iniciar marca o TMA e iniciar de novo nao reinicia`() {
        assertEquals(1_000, iniciada.esqueciInicioTma)
        assertEquals(iniciada, iniciarEsqueci(iniciada, 5_000))
        assertEquals(ESQUECI_MS - 4_000, esqueciRestanteMs(iniciada, 5_000))
    }

    @Test
    fun `RN-44 48 h de TMA removem a senha e mantem a config`() {
        assertTrue(temSenha(iniciada, fim - 1))
        assertEquals(iniciada, concluirEsqueci(iniciada, fim - 1))
        assertFalse(temSenha(iniciada, fim))
        assertEquals(EstadoSenha(), concluirEsqueci(iniciada, fim))
        val config = ConfigBloqueio(setOf(Recurso.YT_SHORTS))
        assertTrue(vigente(config, EstadoTempo(tma = fim), temSenha(iniciada, fim), 0, 0))
    }

    @Test
    fun `RN-44 senha correta cancela a espera`() {
        assertEquals(senha, tentar(iniciada, true, 2_000))
    }

    @Test
    fun `RN-44 cancelar espera sem senha`() {
        assertEquals(senha, cancelarEsqueci(iniciada))
        assertFalse(pedeSenha(Operacao.CANCELAR_ESPERA, true, null, 2_000))
    }

    @Test
    fun `RN-44 contagem de 48 h`() = assertEquals("47:59:12", contagem(ESQUECI_MS - 48_000))

    @Test
    fun `RN-30 RN-44 com senha Horarios vale como Sempre e deixa de valer quando a senha vence`() {
        val config = ConfigBloqueio(setOf(Recurso.YT_SHORTS), modo = Modo.HORARIOS)
        fun vale(senha: EstadoSenha, tma: Long): Boolean {
            val suspeito = EstadoTempo(tma = tma, suspeitoAteTma = tma + 1)
            return vigente(config, suspeito, temSenha(senha, tma), 0, 0)
        }
        assertTrue(vale(senha, 2_000))
        assertFalse(vale(iniciada, fim))
    }
}

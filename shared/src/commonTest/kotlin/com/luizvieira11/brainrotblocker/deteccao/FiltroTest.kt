package com.luizvieira11.brainrotblocker.deteccao

import com.luizvieira11.brainrotblocker.regras.Recurso
import kotlin.test.Test
import kotlin.test.assertEquals

class FiltroTest {

    private val proprio = "com.luizvieira11.brainrotblocker"

    // Filtro vazio no Android vale para todos os pacotes: o serviço leria a tela de qualquer app.
    @Test
    fun `RN-12 RN-14 sem nada marcado o filtro tem so o proprio app`() {
        assertEquals(setOf(proprio), filtroDePacotes(emptySet(), proprio))
    }

    @Test
    fun `RN-12 com recursos o filtro segue a config`() {
        val recursos = setOf(Recurso.YT_SHORTS, Recurso.TIKTOK_APP)
        assertEquals(pacotesMonitorados(recursos), filtroDePacotes(recursos, proprio))
    }
}

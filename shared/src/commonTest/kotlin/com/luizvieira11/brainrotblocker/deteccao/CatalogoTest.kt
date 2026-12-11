package com.luizvieira11.brainrotblocker.deteccao

import com.luizvieira11.brainrotblocker.regras.Recurso
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

private const val YOUTUBE = "com.google.android.youtube"
private const val INSTAGRAM = "com.instagram.android"
private val TIKTOK = setOf("com.zhiliaoapp.musically", "com.ss.android.ugc.trill", "com.zhiliaoapp.musically.go")

class CatalogoTest {

    @Test
    fun `RN-01 cada pacote do catalogo leva ao seu app`() {
        assertEquals(AppAlvo.YOUTUBE, appDoPacote(YOUTUBE))
        assertEquals(AppAlvo.INSTAGRAM, appDoPacote(INSTAGRAM))
        TIKTOK.forEach { assertEquals(AppAlvo.TIKTOK, appDoPacote(it), it) }
    }

    @Test
    fun `RN-01 TikTok e TikTok Lite sao o mesmo cartao`() {
        assertEquals(AppAlvo.TIKTOK, appDoPacote("com.zhiliaoapp.musically"))
        assertEquals(AppAlvo.TIKTOK, appDoPacote("com.zhiliaoapp.musically.go"))
    }

    @Test
    fun `RN-01 pacote fora do catalogo nao e alvo`() {
        listOf(
            "com.luizvieira11.brainrotblocker",
            "com.android.chrome",
            "com.google.android.youtube.tv",
            "",
        ).forEach { assertNull(appDoPacote(it), it) }
    }

    @Test
    fun `RN-12 com todos os recursos monitora exatamente os cinco pacotes`() {
        assertEquals(TIKTOK + YOUTUBE + INSTAGRAM, pacotesMonitorados(Recurso.entries.toSet()))
    }

    @Test
    fun `RN-12 monitora so os pacotes dos recursos ligados`() {
        assertEquals(TIKTOK, pacotesMonitorados(setOf(Recurso.TIKTOK_APP)))
        assertEquals(setOf(YOUTUBE), pacotesMonitorados(setOf(Recurso.YT_SHORTS)))
        assertEquals(setOf(INSTAGRAM), pacotesMonitorados(setOf(Recurso.IG_EXPLORAR)))
    }

    @Test
    fun `RN-12 sem recursos nao monitora nada`() {
        assertEquals(emptySet(), pacotesMonitorados(emptySet()))
    }
}

package com.luizvieira11.brainrotblocker.deteccao

import com.luizvieira11.brainrotblocker.regras.Recurso
import com.luizvieira11.brainrotblocker.regras.appsQuebrados
import com.luizvieira11.brainrotblocker.regras.desbloquear
import kotlin.test.Test
import kotlin.test.assertEquals

class QuebradaTest {

    private val recursos = setOf(Recurso.IG_REELS, Recurso.IG_EXPLORAR, Recurso.YT_SHORTS, Recurso.TIKTOK_APP)
    private val quebrada = Saude(versionCode = 7, quebrada = true)
    private val saude = mapOf(AppAlvo.INSTAGRAM to quebrada)

    private fun versao(codigo: Long?): (AppAlvo) -> Long? = { codigo }

    @Test
    fun `RN-13 RN-16 quebrada na versao instalada aparece e desbloqueia so as chaves do app`() {
        assertEquals(listOf(AppAlvo.INSTAGRAM), appsQuebrados(recursos, saude, versao(7)))
        assertEquals(
            setOf(Recurso.YT_SHORTS, Recurso.TIKTOK_APP),
            desbloquear(recursos, saude, versao(7), AppAlvo.INSTAGRAM),
        )
    }

    @Test
    fun `RN-13 RN-16 outra versao instalada nao aparece nem desbloqueia`() {
        listOf(8L, null).forEach {
            assertEquals(emptyList(), appsQuebrados(recursos, saude, versao(it)))
            assertEquals(recursos, desbloquear(recursos, saude, versao(it), AppAlvo.INSTAGRAM))
        }
    }

    @Test
    fun `RN-16 app inteiro e TikTok nao tem oferta`() {
        val todos = AppAlvo.entries.associateWith { quebrada }
        val inteiro = setOf(Recurso.IG_APP, Recurso.TIKTOK_APP)
        assertEquals(emptyList(), appsQuebrados(inteiro, todos, versao(7)))
        assertEquals(inteiro, desbloquear(inteiro, todos, versao(7), AppAlvo.INSTAGRAM))
        assertEquals(inteiro, desbloquear(inteiro, todos, versao(7), AppAlvo.TIKTOK))
    }

    @Test
    fun `RN-16 app nao marcado nao tem oferta`() {
        assertEquals(emptyList(), appsQuebrados(recursos, mapOf(AppAlvo.INSTAGRAM to Saude(7)), versao(7)))
        assertEquals(recursos, desbloquear(recursos, saude, versao(7), AppAlvo.YOUTUBE))
        assertEquals(emptyList(), appsQuebrados(setOf(Recurso.YT_SHORTS), saude, versao(7)))
    }
}

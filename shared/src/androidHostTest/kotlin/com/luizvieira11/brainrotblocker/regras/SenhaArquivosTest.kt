package com.luizvieira11.brainrotblocker.regras

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** RN-45 e spec 3.5. Lê os arquivos direto, como o `TextosTest`. */
class SenhaArquivosTest {

    private val main = "../androidApp/src/main"

    private fun ler(caminho: String) = File(caminho).takeIf { it.exists() }?.readText(Charsets.UTF_8).orEmpty()

    private fun texto(pasta: String, chave: String) =
        Regex("<string name=\"$chave\">(.*?)</string>", RegexOption.DOT_MATCHES_ALL)
            .find(ler("$main/res/$pasta/strings.xml"))?.groupValues?.get(1).orEmpty()

    @Test
    fun `RN-45 aviso de desativar igual ao da spec`() {
        val daSpec = ler("../spec/ESPECIFICACAO.md").lineSequence().first { "**RN-45" in it }
            .substringAfter("(\"").substringBefore("\")")
        assertTrue(daSpec.startsWith("Desativar"))
        assertEquals(daSpec, texto("values-pt", "admin_aviso_desativar"))
        assertTrue(texto("values", "admin_aviso_desativar").isNotBlank())
    }

    @Test
    fun `RN-45 receiver do admin com BIND_DEVICE_ADMIN e sem politicas`() {
        val manifesto = ler("$main/AndroidManifest.xml")
        listOf(".AdminReceiver", "android.permission.BIND_DEVICE_ADMIN", "android.app.device_admin")
            .forEach { assertTrue(it in manifesto, it) }
        assertTrue(Regex("<uses-policies\\s*/>").containsMatchIn(ler("$main/res/xml/admin.xml")))
    }

    /** Regressão: com contentType o autofill oferecia salvar a senha de controle. */
    @Test
    fun `DESIGN 4-9 senha fora do autofill, sem contentType`() {
        val campo = ler("src/commonMain/kotlin/com/luizvieira11/brainrotblocker/ui/Senha.kt")
        assertTrue("CampoDeSenha" in campo)
        assertTrue("contentType" !in campo)
        // Sem isto o Compose abre a sessão de autofill ao focar, mesmo com a janela excluída.
        assertTrue("contentDataType = ContentDataType.None" in campo)
        val activity = ler("$main/kotlin/com/luizvieira11/brainrotblocker/MainActivity.kt")
        assertTrue("IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS" in activity)
    }

    @Test
    fun `spec 3-5 sem backup nem transferencia entre aparelhos`() {
        val manifesto = ler("$main/AndroidManifest.xml")
        assertTrue("android:allowBackup=\"false\"" in manifesto)
        assertTrue("android:dataExtractionRules=\"@xml/regras_backup\"" in manifesto)
        val regras = ler("$main/res/xml/regras_backup.xml")
        listOf("cloud-backup", "device-transfer").forEach { secao ->
            val corpo = regras.substringAfter("<$secao>", "").substringBefore("</$secao>")
            assertTrue("<exclude domain=\"sharedpref\" path=\".\" />" in corpo, secao)
        }
    }
}

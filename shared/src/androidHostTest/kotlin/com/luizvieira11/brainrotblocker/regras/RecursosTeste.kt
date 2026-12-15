package com.luizvieira11.brainrotblocker.regras

import java.io.File

internal fun lerStringsXml(
    pasta: String,
    caminhoBase: String = "src/commonMain/composeResources",
): Map<String, String> {
    val arquivo = File("$caminhoBase/$pasta/strings.xml")
    if (!arquivo.exists()) return emptyMap()
    return Regex("<string name=\"([^\"]+)\">(.*?)</string>", RegexOption.DOT_MATCHES_ALL)
        .findAll(arquivo.readText(Charsets.UTF_8))
        .associate { it.groupValues[1] to it.groupValues[2] }
}

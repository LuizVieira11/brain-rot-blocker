package com.luizvieira11.brainrotblocker.deteccao

import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/** Árvore no formato do `uiautomator dump`, convertida em [NoTela]. */
fun lerFixture(nome: String, pasta: String = "youtube/21.18.164"): NoTela {
    val arquivo = File("src/androidHostTest/resources/fixtures/$pasta/$nome.xml")
    val hierarquia = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(arquivo).documentElement
    return hierarquia.nos().first().paraNoTela()
}

fun contarNos(no: NoTela): Int = 1 + no.filhos.sumOf(::contarNos)

fun ids(no: NoTela): Set<String> = setOfNotNull(no.viewId) + no.filhos.flatMap(::ids)

fun selecionados(no: NoTela): Set<String> =
    setOfNotNull(no.viewId.takeIf { no.selecionado }) + no.filhos.flatMap(::selecionados)

/** RN-14: devolve os nomes de fixtures XML que ainda contêm texto, descrição ou hint. */
fun arvoreLimpa(pasta: String, arquivos: Array<File>?): List<String> {
    val dica = Regex("""hint=("[^"]+"|'[^']+')""")
    fun limpa(no: NoTela): Boolean = no.texto == null && no.descricao == null && no.filhos.all(::limpa)
    return arquivos.orEmpty()
        .filter { !limpa(lerFixture(it.nameWithoutExtension, pasta)) || dica in it.readText() }
        .map { it.name }
        .sorted()
}

private fun Element.nos(): List<Element> =
    (0 until childNodes.length).mapNotNull { childNodes.item(it) as? Element }.filter { it.tagName == "node" }

private fun Element.paraNoTela(): NoTela = NoTela(
    pacote = getAttribute("package"),
    classe = getAttribute("class"),
    viewId = getAttribute("resource-id").ifEmpty { null },
    texto = getAttribute("text").ifEmpty { null },
    descricao = getAttribute("content-desc").ifEmpty { null },
    selecionado = getAttribute("selected") == "true",
    rolavel = getAttribute("scrollable") == "true",
    filhos = nos().map { it.paraNoTela() },
)

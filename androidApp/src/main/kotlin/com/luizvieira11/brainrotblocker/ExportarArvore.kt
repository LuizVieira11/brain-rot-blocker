package com.luizvieira11.brainrotblocker

import android.graphics.Rect
import android.os.SystemClock
import android.util.Xml
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import org.xmlpull.v1.XmlSerializer
import java.io.File

/** RN-14: só no build debug com a chave ligada. Mesmo formato do `uiautomator dump`. */
internal fun exportarArvore(raiz: AccessibilityNodeInfo, destino: File) {
    // Grava ao lado e renomeia, para o adb nunca puxar um arquivo pela metade.
    val parcial = File(destino.path + ".tmp")
    parcial.outputStream().use { saida ->
        Xml.newSerializer().apply {
            setOutput(saida, "UTF-8")
            startDocument("UTF-8", true)
            startTag("", "hierarchy")
            attribute("", "rotation", "0")
            no(raiz, 0)
            endTag("", "hierarchy")
            endDocument()
        }
    }
    parcial.renameTo(destino)
}

/** RN-14: sonda de rolagem do modo captura; só tempos, classes, IDs e números. */
internal fun exportarEvento(evento: AccessibilityEvent, destino: File) {
    val agoraMs = SystemClock.elapsedRealtime()
    val fonte = evento.source?.viewIdResourceName
    val fonteMs = SystemClock.elapsedRealtime() - agoraMs
    destino.appendText(
        "$agoraMs ${evento.className} $fonte ${evento.scrollDeltaY} ${evento.scrollDeltaX} " +
            "${evento.fromIndex} ${evento.toIndex} ${evento.itemCount} $fonteMs\n",
    )
}

// isChecked: o substituto só existe na API 36.
@Suppress("DEPRECATION")
private fun XmlSerializer.no(no: AccessibilityNodeInfo, indice: Int) {
    val limites = Rect().also(no::getBoundsInScreen)
    startTag("", "node")
    attribute("", "index", indice.toString())
    listOf(
        "text" to no.text,
        "resource-id" to no.viewIdResourceName,
        "class" to no.className,
        "package" to no.packageName,
        "content-desc" to no.contentDescription,
        "checkable" to no.isCheckable,
        "checked" to no.isChecked,
        "clickable" to no.isClickable,
        "enabled" to no.isEnabled,
        "focusable" to no.isFocusable,
        "focused" to no.isFocused,
        "scrollable" to no.isScrollable,
        "long-clickable" to no.isLongClickable,
        "password" to no.isPassword,
        "selected" to no.isSelected,
        "bounds" to limites.toShortString(),
    ).forEach { (nome, valor) -> attribute("", nome, limpo(valor?.toString().orEmpty())) }
    for (i in 0 until no.childCount) {
        val filho = no.getChild(i) ?: continue
        if (filho.isVisibleToUser) no(filho, i)
    }
    endTag("", "node")
}

/** Caracteres fora do XML 1.0 (inclusive surrogates) viram "?". */
private fun limpo(texto: String): String = buildString {
    texto.forEach { c ->
        append(if (c == '\t' || c == '\n' || c == '\r' || c in ' '..'퟿' || c in ''..'�') c else '?')
    }
}

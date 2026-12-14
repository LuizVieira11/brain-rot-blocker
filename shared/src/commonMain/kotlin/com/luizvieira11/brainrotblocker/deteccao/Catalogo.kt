package com.luizvieira11.brainrotblocker.deteccao

import com.luizvieira11.brainrotblocker.regras.Recurso

/** RN-01: apps conhecidos. */
enum class AppAlvo(val pacotes: Set<String>, val recursos: Set<Recurso>, val appInteiro: Recurso) {
    YOUTUBE(
        setOf("com.google.android.youtube"),
        setOf(Recurso.YT_SHORTS, Recurso.YT_APP),
        Recurso.YT_APP,
    ),
    INSTAGRAM(
        setOf("com.instagram.android"),
        setOf(Recurso.IG_REELS, Recurso.IG_EXPLORAR, Recurso.IG_PARA_VOCE, Recurso.IG_APP),
        Recurso.IG_APP,
    ),
    TIKTOK(
        setOf("com.zhiliaoapp.musically", "com.ss.android.ugc.trill", "com.zhiliaoapp.musically.go"),
        setOf(Recurso.TIKTOK_APP),
        Recurso.TIKTOK_APP,
    ),
}

fun appDoPacote(pacote: String): AppAlvo? = AppAlvo.entries.find { pacote in it.pacotes }

/** RN-12: só os pacotes de apps com algum recurso ligado. */
fun pacotesMonitorados(recursos: Set<Recurso>): Set<String> =
    AppAlvo.entries.filter { app -> app.recursos.any { it in recursos } }.flatMap { it.pacotes }.toSet()

/** RN-12 e RN-14: no Android, filtro vazio é "todos os pacotes"; sem nada a observar, sobra o próprio app. */
fun filtroDePacotes(recursos: Set<Recurso>, proprio: String, navegadores: Set<String> = emptySet()): Set<String> =
    (pacotesMonitorados(recursos) + navegadores).ifEmpty { setOf(proprio) }

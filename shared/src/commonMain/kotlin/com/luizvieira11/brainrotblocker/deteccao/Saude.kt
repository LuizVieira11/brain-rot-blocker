package com.luizvieira11.brainrotblocker.deteccao

import com.luizvieira11.brainrotblocker.regras.INTERVALO_MAXIMO_AMOSTRA_MS
import com.luizvieira11.brainrotblocker.regras.Recurso

private const val SEM_RECONHECER_MS = 3 * 60_000L
private const val SESSOES_SEM_RECONHECER = 2

/** RN-13, por app. [armada]: a versão instalada ainda não mostrou nenhuma tela conhecida. */
data class Saude(
    val versionCode: Long? = null,
    val armada: Boolean = false,
    val tmaUltimaTelaReconhecida: Long? = null,
    val tmaSemReconhecer: Long = 0,
    val sessoesSemReconhecer: Int = 0,
    val quebrada: Boolean = false,
    val avisado: Boolean = false,
)

/** RN-13: só onde há tela para reconhecer. App inteiro não depende dela, e o TikTok só tem isso. */
fun monitoraSaude(recursos: Set<Recurso>, app: AppAlvo): Boolean =
    app != AppAlvo.TIKTOK && app.appInteiro !in recursos && app.recursos.any { it in recursos }

/**
 * Uma leitura do app em primeiro plano. A contagem só arma em versão nova (a primeira vista conta) e
 * desarma na primeira tela reconhecida: quem só usa telas sem ID conhecido não ganha o desbloqueio.
 * [anteriorTma] é a leitura anterior na mesma visita; sem ela, ou a mais de 30 s, é outra sessão.
 */
fun observarSaude(saude: Saude, versionCode: Long, reconhecida: Boolean, tma: Long, anteriorTma: Long?): Saude {
    val atual = if (versionCode == saude.versionCode) {
        saude
    } else {
        Saude(versionCode, armada = true, tmaUltimaTelaReconhecida = saude.tmaUltimaTelaReconhecida)
    }
    if (reconhecida) {
        return atual.copy(
            armada = false,
            tmaUltimaTelaReconhecida = tma,
            tmaSemReconhecer = 0,
            sessoesSemReconhecer = 0,
            quebrada = false,
        )
    }
    if (!atual.armada) return atual
    val intervalo = anteriorTma?.let { tma - it }?.takeIf {
        atual.sessoesSemReconhecer > 0 && it <= INTERVALO_MAXIMO_AMOSTRA_MS
    }
    val tempo = atual.tmaSemReconhecer + (intervalo ?: 0)
    val sessoes = atual.sessoesSemReconhecer + if (intervalo == null) 1 else 0
    return atual.copy(
        tmaSemReconhecer = tempo,
        sessoesSemReconhecer = sessoes,
        quebrada = atual.quebrada || (tempo >= SEM_RECONHECER_MS && sessoes >= SESSOES_SEM_RECONHECER),
    )
}

/** RN-13: uma vez por versionCode (quem avisa marca [Saude.avisado]). */
fun deveAvisar(saude: Saude): Boolean = saude.quebrada && !saude.avisado

/** RN-16: só as chaves do app marcado, sem senha. Sem a marca, ou onde a detecção não importa, nada muda. */
fun desbloquearQuebrado(recursos: Set<Recurso>, saude: Map<AppAlvo, Saude>, app: AppAlvo): Set<Recurso> =
    if (saude[app]?.quebrada == true && monitoraSaude(recursos, app)) recursos - app.recursos else recursos

/* Persistência (RN-33): "APP.campo"; nulo é chave ausente, booleano é 0 ou 1. */
fun saudeParaMapa(saude: Map<AppAlvo, Saude>): Map<String, Long> = buildMap {
    saude.forEach { (app, s) ->
        fun por(campo: String, valor: Long?) {
            if (valor != null) put("${app.name}.$campo", valor)
        }
        por("versionCode", s.versionCode)
        por("armada", if (s.armada) 1 else 0)
        por("reconhecidaTma", s.tmaUltimaTelaReconhecida)
        por("semReconhecer", s.tmaSemReconhecer)
        por("sessoes", s.sessoesSemReconhecer.toLong())
        por("quebrada", if (s.quebrada) 1 else 0)
        por("avisado", if (s.avisado) 1 else 0)
    }
}

fun saudeDeMapa(mapa: Map<String, Long>): Map<AppAlvo, Saude> = AppAlvo.entries
    .filter { app -> mapa.keys.any { it.startsWith("${app.name}.") } }
    .associateWith { app ->
        fun campo(nome: String) = mapa["${app.name}.$nome"]
        Saude(
            versionCode = campo("versionCode"),
            armada = campo("armada") == 1L,
            tmaUltimaTelaReconhecida = campo("reconhecidaTma"),
            tmaSemReconhecer = campo("semReconhecer") ?: 0,
            sessoesSemReconhecer = campo("sessoes")?.toInt() ?: 0,
            quebrada = campo("quebrada") == 1L,
            avisado = campo("avisado") == 1L,
        )
    }

package com.luizvieira11.brainrotblocker.regras

const val MINUTO_MS = 60_000L
const val DIA_MS = 86_400_000L
private const val MINUTOS_NO_DIA = 24 * 60
const val INTERVALO_MAXIMO_AMOSTRA_MS = 30_000L
private const val ZERAMENTO_SUSPEITO_MS = 20 * 60 * MINUTO_MS
private const val SUSPEITA_MS = DIA_MS
private const val TOLERANCIA_HORA_MS = 2 * MINUTO_MS
val DURACOES_PAUSA_MIN = setOf(5, 15, 30)
const val MAX_PAUSAS_POR_DURACAO = 5
const val MAX_FAIXAS = 10

data class DataLocal(val dia: Long, val diaSemana: DiaSemana, val minuto: Int, val msDesdeMeiaNoite: Long)

/** RN-22: [DataLocal.dia] conta desde 1970-01-01, uma quinta. */
fun dataLocal(epochMs: Long, offsetFusoMin: Int): DataLocal {
    val local = epochMs + offsetFusoMin * MINUTO_MS
    val dia = local.floorDiv(DIA_MS)
    val ms = local.mod(DIA_MS)
    val semana = DiaSemana.entries[(dia + DiaSemana.QUI.ordinal).mod(DiaSemana.entries.size)]
    return DataLocal(dia, semana, (ms / MINUTO_MS).toInt(), ms)
}

private fun minutoValido(minuto: Int) = minuto in 0 until MINUTOS_NO_DIA && minuto % 5 == 0

/** RN-21. */
fun faixaValida(faixa: Faixa): Boolean =
    minutoValido(faixa.inicioMin) && minutoValido(faixa.fimMin) &&
        faixa.inicioMin != faixa.fimMin && faixa.dias.isNotEmpty()

fun faixasValidas(faixas: List<Faixa>): Boolean = faixas.size <= MAX_FAIXAS && faixas.all(::faixaValida)

/** RN-21: a faixa que cruza a meia-noite pertence ao dia do início. */
fun faixaVale(faixa: Faixa, local: DataLocal): Boolean {
    if (faixa.fimMin > faixa.inicioMin) {
        return local.diaSemana in faixa.dias && local.minuto >= faixa.inicioMin && local.minuto < faixa.fimMin
    }
    if (local.minuto >= faixa.inicioMin) return local.diaSemana in faixa.dias
    val vespera = DiaSemana.entries[(local.diaSemana.ordinal - 1).mod(DiaSemana.entries.size)]
    return local.minuto < faixa.fimMin && vespera in faixa.dias
}

data class EstadoTempo(
    val tma: Long = 0,
    val ultimoElapsed: Long = 0,
    val bootCount: Int? = null,
    val pausaAteTma: Long? = null,
    val pausasHoje: Int = 0,
    val pausasPorDuracao: Map<Int, Int> = emptyMap(),
    val diaPausas: Long? = null,
    val consumoDia: Long? = null,
    val consumoMs: Long = 0,
    val ultimoZeramentoTma: Long = 0,
    val suspeitoAteTma: Long? = null,
)

/** RN-29. Sem BOOT_COUNT, elapsed menor que o anterior é o sinal de reinício. */
fun atualizarTma(estado: EstadoTempo, elapsedMs: Long, bootCount: Int?): EstadoTempo {
    val reiniciou = if (bootCount != null && estado.bootCount != null) {
        bootCount != estado.bootCount
    } else {
        elapsedMs < estado.ultimoElapsed
    }
    val soma = if (reiniciou) elapsedMs else (elapsedMs - estado.ultimoElapsed).coerceAtLeast(0)
    return estado.copy(tma = estado.tma + soma, ultimoElapsed = elapsedMs, bootCount = bootCount)
}

/** RN-23. */
fun limiteValido(minutos: Int, dias: Set<DiaSemana>): Boolean = minutos in 5..240 && minutos % 5 == 0 && dias.isNotEmpty()

/** RN-26, RN-30a e RN-31: só data posterior zera; suspeito, só 20 h de TMA depois do último zeramento. */
private fun zera(tempo: EstadoTempo, hoje: Long): Boolean {
    val dia = tempo.consumoDia ?: return true
    return hoje > dia && (!suspeito(tempo) || tempo.tma - tempo.ultimoZeramentoTma >= ZERAMENTO_SUSPEITO_MS)
}

/** Sempre pela data do instante da avaliação, sem esperar amostra (RN-26). */
fun consumoHoje(tempo: EstadoTempo, hoje: Long): Long = if (zera(tempo, hoje)) 0 else tempo.consumoMs

/** RN-25. Ao zerar, o novo dia só recebe o que veio depois da meia-noite. */
fun registrarConsumo(tempo: EstadoTempo, data: DataLocal, dtMs: Long): EstadoTempo {
    if (dtMs !in 0..INTERVALO_MAXIMO_AMOSTRA_MS) return tempo
    return if (zera(tempo, data.dia)) {
        tempo.copy(
            consumoDia = data.dia,
            consumoMs = minOf(dtMs, data.msDesdeMeiaNoite),
            ultimoZeramentoTma = tempo.tma,
        )
    } else {
        tempo.copy(consumoMs = tempo.consumoMs + dtMs)
    }
}

/**
 * RN-25, a cada leitura válida. [anteriorMs] é a leitura contável anterior; o segundo valor é a base da
 * próxima: leitura não contável a apaga, para o tempo fora não entrar.
 */
fun amostrar(tempo: EstadoTempo, data: DataLocal, anteriorMs: Long?, contavel: Boolean, agoraMs: Long): Pair<EstadoTempo, Long?> {
    if (!contavel) return tempo to null
    return (if (anteriorMs == null) tempo else registrarConsumo(tempo, data, agoraMs - anteriorMs)) to agoraMs
}

/** RN-25: sem tela provada (raiz nula ou tela desligada) a base da amostra cai. */
fun baseDaAmostra(baseMs: Long?, telaProvada: Boolean): Long? = baseMs.takeIf { telaProvada }

/** RN-27. */
fun pausaAtiva(tempo: EstadoTempo): Boolean = tempo.pausaAteTma != null && tempo.tma < tempo.pausaAteTma

/** RN-27: ms até faltar 1 min para o fim da pausa (0 se já está no último minuto; null se inativa). */
fun restanteParaAvisoPausaMs(tempo: EstadoTempo): Long? {
    val fim = tempo.pausaAteTma ?: return null
    val restante = fim - tempo.tma
    if (restante <= 0L) return null
    return (restante - MINUTO_MS).coerceAtLeast(0L)
}

/** RN-27: dispara uma única vez quando a pausa cruza 1 min restante. */
fun avisoUmMinutoPausa(antes: EstadoTempo, depois: EstadoTempo): Boolean =
    restanteParaAvisoPausaMs(antes).let { it != null && it > 0L } &&
        restanteParaAvisoPausaMs(depois) == 0L

private fun diaNovo(tempo: EstadoTempo, hoje: Long): Boolean = tempo.diaPausas == null || hoje > tempo.diaPausas

/** RN-27: null é recusa. Data que volta não renova as pausas do dia (como na RN-31). */
fun pausar(tempo: EstadoTempo, minutos: Int, hoje: Long, cota: CotaPausas = CotaPausas()): EstadoTempo? {
    if (minutos !in DURACOES_PAUSA_MIN || pausaAtiva(tempo)) return null
    val novo = diaNovo(tempo, hoje)
    val usadas = if (novo) emptyMap() else tempo.pausasPorDuracao
    val desta = usadas[minutos] ?: 0
    if (!cota.semLimite && desta >= (cota.porDuracao[minutos] ?: 0)) return null
    return tempo.copy(
        pausaAteTma = tempo.tma + minutos * MINUTO_MS,
        pausasHoje = (if (novo) 0 else tempo.pausasHoje) + 1,
        pausasPorDuracao = usadas + (minutos to desta + 1),
        diaPausas = if (novo) hoje else tempo.diaPausas,
    )
}

fun retomar(tempo: EstadoTempo): EstadoTempo = tempo.copy(pausaAteTma = null)

/** RN-30. */
fun suspeito(tempo: EstadoTempo): Boolean = tempo.suspeitoAteTma != null && tempo.tma < tempo.suspeitoAteTma

private fun marcarSuspeito(tempo: EstadoTempo) = tempo.copy(suspeitoAteTma = tempo.tma + SUSPEITA_MS)

fun mudouHora(tempo: EstadoTempo, automatica: Boolean, discrepanciaMs: Long): EstadoTempo =
    if (!automatica && (discrepanciaMs > TOLERANCIA_HORA_MS || discrepanciaMs < -TOLERANCIA_HORA_MS)) {
        marcarSuspeito(tempo)
    } else {
        tempo
    }

fun mudouFuso(tempo: EstadoTempo, automatico: Boolean): EstadoTempo = if (automatico) tempo else marcarSuspeito(tempo)

/** RN-28. */
fun vigente(config: ConfigBloqueio, tempo: EstadoTempo, temSenha: Boolean, agoraEpochMs: Long, offsetFusoMin: Int): Boolean {
    if (!config.protecaoLigada || pausaAtiva(tempo)) return false
    val local = dataLocal(agoraEpochMs, offsetFusoMin)
    return when (config.modo) {
        Modo.SEMPRE -> true
        Modo.HORARIOS -> (temSenha && suspeito(tempo)) || config.faixas.any { faixaVale(it, local) }
        Modo.LIMITE_DIARIO ->
            local.diaSemana in config.diasLimite && consumoHoje(tempo, local.dia) >= config.limiteMin * MINUTO_MS
    }
}

/** RN-24: a amostra que cruza o último minuto; sem marca guardada, o consumo só cruza uma vez. */
fun avisoUmMinuto(config: ConfigBloqueio, antes: EstadoTempo, depois: EstadoTempo, hoje: DataLocal): Boolean {
    if (config.modo != Modo.LIMITE_DIARIO || !config.protecaoLigada) return false
    if (hoje.diaSemana !in config.diasLimite || pausaAtiva(depois)) return false
    val marca = config.limiteMin * MINUTO_MS - MINUTO_MS
    return consumoHoje(antes, hoje.dia) < marca && consumoHoje(depois, hoje.dia) >= marca
}

/* Persistência (spec 6.2, RN-33): uma chave por campo; nulo é chave ausente. */
fun EstadoTempo.paraMapa(): Map<String, Long> = listOfNotNull(
    "tma" to tma,
    "ultimoElapsed" to ultimoElapsed,
    bootCount?.let { "bootCount" to it.toLong() },
    pausaAteTma?.let { "pausaAteTma" to it },
    "pausasHoje" to pausasHoje.toLong(),
    *pausasPorDuracao.filterValues { it > 0 }.map { (minutos, usadas) -> "pausasPorDuracao$minutos" to usadas.toLong() }
        .toTypedArray(),
    diaPausas?.let { "diaPausas" to it },
    consumoDia?.let { "consumoDia" to it },
    "consumoMs" to consumoMs,
    "ultimoZeramentoTma" to ultimoZeramentoTma,
    suspeitoAteTma?.let { "suspeitoAteTma" to it },
).toMap()

fun estadoTempoDeMapa(mapa: Map<String, Long>): EstadoTempo = EstadoTempo(
    tma = mapa["tma"] ?: 0,
    ultimoElapsed = mapa["ultimoElapsed"] ?: 0,
    bootCount = mapa["bootCount"]?.toInt(),
    pausaAteTma = mapa["pausaAteTma"],
    pausasHoje = mapa["pausasHoje"]?.toInt() ?: 0,
    pausasPorDuracao = DURACOES_PAUSA_MIN.mapNotNull { minutos ->
        mapa["pausasPorDuracao$minutos"]?.let { minutos to it.toInt() }
    }.toMap(),
    diaPausas = mapa["diaPausas"],
    consumoDia = mapa["consumoDia"],
    consumoMs = mapa["consumoMs"] ?: 0,
    ultimoZeramentoTma = mapa["ultimoZeramentoTma"] ?: 0,
    suspeitoAteTma = mapa["suspeitoAteTma"],
)

/** RN-27: quantas restam hoje de cada duração; nulo é sem limite. */
fun pausasRestantes(tempo: EstadoTempo, hoje: Long, cota: CotaPausas = CotaPausas()): Map<Int, Int>? {
    if (cota.semLimite) return null
    val usadas = if (diaNovo(tempo, hoje)) emptyMap() else tempo.pausasPorDuracao
    return DURACOES_PAUSA_MIN.associateWith { ((cota.porDuracao[it] ?: 0) - (usadas[it] ?: 0)).coerceAtLeast(0) }
}

fun cotaValida(cota: CotaPausas): Boolean =
    cota.porDuracao.keys == DURACOES_PAUSA_MIN && cota.porDuracao.values.all { it in 0..MAX_PAUSAS_POR_DURACAO }

fun pausasDesligadas(cota: CotaPausas): Boolean = !cota.semLimite && cota.porDuracao.values.all { it == 0 }

/** RN-41: só diminuir é livre. */
fun pausasExigemSenha(antes: CotaPausas, depois: CotaPausas): Boolean = !antes.semLimite &&
    (depois.semLimite || depois.porDuracao.any { (minutos, vezes) -> vezes > (antes.porDuracao[minutos] ?: 0) })

/** Fim da pausa em hora de relógio, para mostrar; a pausa em si é medida em TMA (RN-27). */
fun fimDaPausaEpoch(tempo: EstadoTempo, agoraEpochMs: Long): Long? {
    val fim = tempo.pausaAteTma?.takeIf { pausaAtiva(tempo) } ?: return null
    return agoraEpochMs + (fim - tempo.tma)
}

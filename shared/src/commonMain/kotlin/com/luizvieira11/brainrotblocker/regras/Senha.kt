package com.luizvieira11.brainrotblocker.regras

const val ITERACOES_PBKDF2 = 120_000
const val ALGORITMO_SENHA = "PBKDF2WithHmacSHA256"
const val TAMANHO_SAL = 16
const val TAMANHO_MINIMO_SENHA = 10
const val SESSAO_MS = 5 * MINUTO_MS
const val ESQUECI_MS = 48 * 60 * MINUTO_MS
private const val ERROS_SEM_ESPERA = 4
private const val ESPERA_MAXIMA_MS = 60 * MINUTO_MS

enum class FaltaSenha { TAMANHO, MAIUSCULA, NUMERO, ESPECIAL }

/** RN-40 e A-05: maiúscula conta como letra; especial não é letra, dígito nem espaço. */
fun faltas(senha: String): List<FaltaSenha> = listOfNotNull(
    FaltaSenha.TAMANHO.takeIf { senha.length < TAMANHO_MINIMO_SENHA },
    FaltaSenha.MAIUSCULA.takeIf { senha.none { it.isUpperCase() } },
    FaltaSenha.NUMERO.takeIf { senha.none { it.isDigit() } },
    FaltaSenha.ESPECIAL.takeIf { senha.none { !it.isLetterOrDigit() && !it.isWhitespace() } },
)

fun senhaValida(senha: String, repetida: String): Boolean = faltas(senha).isEmpty() && senha == repetida

/** RN-40, RN-43 e RN-44. Sem hash e sal não há senha. */
data class EstadoSenha(
    val hash: String? = null,
    val sal: String? = null,
    val iteracoes: Int = ITERACOES_PBKDF2,
    val algoritmo: String = ALGORITMO_SENHA,
    val errosSeguidos: Int = 0,
    val esperaAteTma: Long? = null,
    val esqueciInicioTma: Long? = null,
)

/** RN-44: vencida a espera de 48 h já não há senha, mesmo antes de alguém gravar a remoção. */
fun temSenha(senha: EstadoSenha, tma: Long): Boolean =
    senha.hash != null && senha.sal != null && !esqueciVenceu(senha, tma)

/** RN-43: 1, 2, 4... até 60 min, a partir do quinto erro. */
fun esperaMs(erros: Int): Long? =
    if (erros <= ERROS_SEM_ESPERA) {
        null
    } else {
        minOf(MINUTO_MS shl minOf(erros - ERROS_SEM_ESPERA - 1, 6), ESPERA_MAXIMA_MS)
    }

fun emEspera(senha: EstadoSenha, tma: Long): Boolean = senha.esperaAteTma != null && tma < senha.esperaAteTma

/** RN-43; RN-44: o acerto cancela o "esqueci". Durante a espera nada muda. */
fun tentar(senha: EstadoSenha, acertou: Boolean, tma: Long): EstadoSenha {
    if (emEspera(senha, tma)) return senha
    if (acertou) return senha.copy(errosSeguidos = 0, esperaAteTma = null, esqueciInicioTma = null)
    val erros = senha.errosSeguidos + 1
    return senha.copy(errosSeguidos = erros, esperaAteTma = esperaMs(erros)?.let { tma + it })
}

data class CampoSenha(val habilitado: Boolean, val esperaRestanteMs: Long?, val tentativasRestantes: Int?)

fun campoSenha(senha: EstadoSenha, tma: Long): CampoSenha {
    val espera = senha.esperaAteTma?.takeIf { emEspera(senha, tma) }?.let { it - tma }
    val restantes = (ERROS_SEM_ESPERA - senha.errosSeguidos).takeIf { senha.errosSeguidos in 1 until ERROS_SEM_ESPERA }
    return CampoSenha(espera == null, espera, restantes)
}

/** RN-44: iniciar de novo não reinicia a contagem. */
fun iniciarEsqueci(senha: EstadoSenha, tma: Long): EstadoSenha =
    if (senha.esqueciInicioTma != null) senha else senha.copy(esqueciInicioTma = tma)

fun cancelarEsqueci(senha: EstadoSenha): EstadoSenha = senha.copy(esqueciInicioTma = null)

/** Nulo: não há espera em curso. Zero ou menos: venceu. */
fun esqueciRestanteMs(senha: EstadoSenha, tma: Long): Long? = senha.esqueciInicioTma?.let { it + ESQUECI_MS - tma }

private fun esqueciVenceu(senha: EstadoSenha, tma: Long): Boolean =
    esqueciRestanteMs(senha, tma).let { it != null && it <= 0 }

fun concluirEsqueci(senha: EstadoSenha, tma: Long): EstadoSenha =
    if (esqueciVenceu(senha, tma)) EstadoSenha() else senha

/** RN-42. */
fun liberarSessao(tma: Long): Long = tma + SESSAO_MS

fun sessaoLiberada(liberadoAteTma: Long?, tma: Long): Boolean = liberadoAteTma != null && tma < liberadoAteTma

/** RN-41, RN-27, RN-16, RN-44 e RN-46. */
enum class Operacao(val exigeSenha: Boolean) {
    SALVAR_BLOQUEIO(true), DESLIGAR_ADMIN(true), SENHA(true), HISTORICO(true), PAUSAS(true),
    SITES(true), DESLIGAR_VPN(true), REMOVER_SITE(true),
    PAUSAR(false), RETOMAR(false), CANCELAR_ESPERA(false), DESBLOQUEAR_QUEBRADO(false), LIGAR_ADMIN(false), RELIGAR_VPN(false),
}

/** RN-42: trocar ou remover a senha não aproveita a sessão liberada. */
fun pedeSenha(op: Operacao, temSenha: Boolean, liberadoAteTma: Long?, tma: Long): Boolean =
    op.exigeSenha && temSenha && (op == Operacao.SENHA || !sessaoLiberada(liberadoAteTma, tma))

/** RN-41: só ligar mais é livre. [antes] é o rascunho do início da edição, não o salvo. */
fun edicaoExigeSenha(antes: ConfigBloqueio, depois: ConfigBloqueio): Boolean =
    !depois.recursos.containsAll(antes.recursos) ||
        (Recurso.IG_EXPLORAR in antes.recursos &&
            antes.modoExplorar == ModoExplorar.TUDO && depois.modoExplorar == ModoExplorar.SO_BUSCA) ||
        antes.modo != depois.modo ||
        antes.faixas != depois.faixas ||
        antes.limiteMin != depois.limiteMin ||
        antes.diasLimite != depois.diasLimite ||
        (antes.protecaoLigada && !depois.protecaoLigada)

fun sitesMudaram(antes: ConfigBloqueio, depois: ConfigBloqueio): Boolean =
    antes.metodoSites != depois.metodoSites || antes.provedorId != depois.provedorId

/** RN-41: escolher o método saindo de NENHUM só liga mais. */
fun sitesExigemSenha(antes: ConfigBloqueio, depois: ConfigBloqueio): Boolean =
    antes.metodoSites != MetodoSites.NENHUM && sitesMudaram(antes, depois)

/** "00:59", "47:59:12": segundos arredondados para cima. */
fun contagem(ms: Long): String {
    val segundos = (ms.coerceAtLeast(0) + 999) / 1000
    fun dois(valor: Long) = valor.toString().padStart(2, '0')
    val horas = segundos / 3600
    val curto = "${dois(segundos / 60 % 60)}:${dois(segundos % 60)}"
    return if (horas > 0) "${dois(horas)}:$curto" else curto
}

/* Persistência (spec 6.2, RN-33): uma chave por campo, em texto; nulo é chave ausente. */
fun EstadoSenha.paraMapa(): Map<String, String> = listOfNotNull(
    hash?.let { "hash" to it },
    sal?.let { "sal" to it },
    "iteracoes" to iteracoes.toString(),
    "algoritmo" to algoritmo,
    "errosSeguidos" to errosSeguidos.toString(),
    esperaAteTma?.let { "esperaAteTma" to it.toString() },
    esqueciInicioTma?.let { "esqueciInicioTma" to it.toString() },
).toMap()

fun estadoSenhaDeMapa(mapa: Map<String, String>): EstadoSenha = EstadoSenha(
    hash = mapa["hash"],
    sal = mapa["sal"],
    iteracoes = mapa["iteracoes"]?.toIntOrNull() ?: ITERACOES_PBKDF2,
    algoritmo = mapa["algoritmo"] ?: ALGORITMO_SENHA,
    errosSeguidos = mapa["errosSeguidos"]?.toIntOrNull() ?: 0,
    esperaAteTma = mapa["esperaAteTma"]?.toLongOrNull(),
    esqueciInicioTma = mapa["esqueciInicioTma"]?.toLongOrNull(),
)

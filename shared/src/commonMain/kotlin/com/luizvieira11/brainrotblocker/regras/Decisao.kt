package com.luizvieira11.brainrotblocker.regras

import com.luizvieira11.brainrotblocker.deteccao.AppAlvo
import com.luizvieira11.brainrotblocker.deteccao.appDoPacote

// shortcut: configuração fixa; as telas da Etapa 7 substituem.
val RECURSOS_FIXOS: Set<Recurso> = setOf(Recurso.TIKTOK_APP)

const val INTERVALO_MINIMO_ACAO_MS = 400L

/** RN-07. */
fun decidir(recursos: Set<Recurso>, pacote: String): Acao {
    val regra = appDoPacote(pacote)?.appInteiro ?: return Acao.Nenhuma
    return if (regra in recursos) Acao.Inicio(regra) else Acao.Nenhuma
}

/** RN-06: trava contra laço. */
fun podeAgir(agoraMs: Long, ultimaAcaoMs: Long?): Boolean =
    ultimaAcaoMs == null || agoraMs - ultimaAcaoMs >= INTERVALO_MINIMO_ACAO_MS

/** RN-07: só o app inteiro, e só onde o Android ainda deixa (9 a 13). */
fun encerraProcesso(acao: Acao, sdkInt: Int): Boolean =
    sdkInt in 28..33 && acao is Acao.Inicio && AppAlvo.entries.any { it.appInteiro == acao.alvo }

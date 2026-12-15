package com.luizvieira11.brainrotblocker.sites

import com.luizvieira11.brainrotblocker.regras.MINUTO_MS
import com.luizvieira11.brainrotblocker.regras.MetodoSites
import com.luizvieira11.brainrotblocker.regras.TipoEvento
import com.luizvieira11.brainrotblocker.regras.navegadoresBloqueados

/** RN-51: hostname para o DNS Privado; IPs para a VPN (Etapa 10). */
data class Provedor(val id: String, val hostname: String, val ips: List<String>)

const val PROVEDOR_PADRAO = "cleanbrowsing-adult"

/** Spec 2.5.1. */
val PROVEDORES: List<Provedor> = listOf(
    Provedor(
        PROVEDOR_PADRAO,
        "adult-filter-dns.cleanbrowsing.org",
        listOf("185.228.168.10", "185.228.169.11"),
    ),
    Provedor(
        "cleanbrowsing-family",
        "family-filter-dns.cleanbrowsing.org",
        listOf("185.228.168.168", "185.228.169.168"),
    ),
    Provedor(
        "cloudflare-families",
        "family.cloudflare-dns.com",
        listOf("1.1.1.3", "1.0.0.3", "2606:4700:4700::1113", "2606:4700:4700::1003"),
    ),
    Provedor("adguard-family", "family.adguard-dns.com", listOf("94.140.14.15", "94.140.15.16")),
)

fun provedor(id: String): Provedor = PROVEDORES.find { it.id == id } ?: PROVEDORES.first()

/** RN-52. */
enum class EstadoDns { VERIFICADO, OUTRO_HOST, AUTOMATICO, DESLIGADO, SEM_REDE }

fun estadoDnsPrivado(ativo: Boolean, nome: String?, esperado: String, temRede: Boolean): EstadoDns = when {
    !temRede -> EstadoDns.SEM_REDE
    !ativo -> EstadoDns.DESLIGADO
    nome == null -> EstadoDns.AUTOMATICO
    nome.equals(esperado, ignoreCase = true) -> EstadoDns.VERIFICADO
    else -> EstadoDns.OUTRO_HOST
}

/** O que o Android diz da rede padrão. */
data class LeituraDns(val ativo: Boolean, val nome: String?, val temRede: Boolean)

/** Spec 6.1. [avisoTma]: último aviso da RN-53. */
data class EstadoSites(val jaFuncionou: Boolean = false, val desligadoPorFora: Boolean = false, val avisoTma: Long? = null)

private const val INTERVALO_AVISO_MS = 1 * MINUTO_MS

/** RN-53 e RN-58: respeita o cooldown de 1 min entre notificações. */
fun podeNotificarSites(estado: EstadoSites, tma: Long): Pair<EstadoSites, Boolean> {
    val avisa = estado.avisoTma == null || tma - estado.avisoTma >= INTERVALO_AVISO_MS
    return estado.copy(avisoTma = if (avisa) tma else estado.avisoTma) to avisa
}

/** RN-53 e RN-58: o novo estado e se é hora de notificar. SEM_REDE não muda nada. */
fun observarDns(antes: EstadoSites, dns: EstadoDns, tma: Long): Pair<EstadoSites, Boolean> = when {
    dns == EstadoDns.SEM_REDE -> antes to false
    dns == EstadoDns.VERIFICADO -> antes.copy(jaFuncionou = true, desligadoPorFora = false) to false
    !antes.jaFuncionou || antes.desligadoPorFora -> antes to false
    else -> podeNotificarSites(antes.copy(desligadoPorFora = true), tma)
}

/** RN-56 e RN-58: estado da VPN local; cai por fora quando estava ativa e para. */
fun observarVpn(antes: EstadoSites, ativa: Boolean, tma: Long): Pair<EstadoSites, Boolean> = when {
    ativa -> antes.copy(jaFuncionou = true, desligadoPorFora = false) to false
    !antes.jaFuncionou || antes.desligadoPorFora -> antes to false
    else -> podeNotificarSites(antes.copy(desligadoPorFora = true), tma)
}

/** RN-58: desligar a VPN pelo app (com senha) zera o estado para não travar navegadores. */
fun vpnDesligadaPeloApp(@Suppress("UNUSED_PARAMETER") antes: EstadoSites): EstadoSites = EstadoSites()

/** DNS privado em modo estrito (hostname definido) conflita com a VPN local de DNS. */
fun dnsEstritoConflitaComVpn(dns: LeituraDns): Boolean =
    dns.temRede && dns.ativo && dns.nome != null

/** RN-46: só na passagem de ligado para desligado por fora. */
fun eventosSites(antes: EstadoSites, depois: EstadoSites, temSenha: Boolean, metodo: MetodoSites): List<TipoEvento> {
    if (antes.desligadoPorFora || !depois.desligadoPorFora) return emptyList()
    // shortcut: senha criada com o DNS já desligado não gera o evento dos navegadores.
    val queda = if (metodo == MetodoSites.VPN_LOCAL) TipoEvento.VPN_DERRUBADA else TipoEvento.DNS_DESLIGADO
    return listOfNotNull(
        queda,
        TipoEvento.NAVEGADORES_BLOQUEADOS.takeIf { navegadoresBloqueados(temSenha, metodo, depois) },
    )
}

/** RN-59: quem responde a um endereço web genérico, menos o próprio app. */
fun navegadores(respondem: Collection<String>, proprio: String): Set<String> = respondem.toSet() - proprio

/* Persistência (spec 6.2, RN-33): uma chave por campo, em texto; nulo é chave ausente. */
fun EstadoSites.paraMapa(): Map<String, String> = listOfNotNull(
    "jaFuncionou" to jaFuncionou.toString(),
    "desligadoPorFora" to desligadoPorFora.toString(),
    avisoTma?.let { "avisoTma" to it.toString() },
).toMap()

fun estadoSitesDeMapa(mapa: Map<String, String>): EstadoSites = EstadoSites(
    jaFuncionou = mapa["jaFuncionou"] == "true",
    desligadoPorFora = mapa["desligadoPorFora"] == "true",
    avisoTma = mapa["avisoTma"]?.toLongOrNull(),
)

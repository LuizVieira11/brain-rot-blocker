# Etapa 11 + `/untangle-codebase` — onde parou (2026-12-15)

Etapa 11 (7 ajustes + pausa permitida sem senha) commitada em `b77746b`. Em seguida foi executado o refactor `/untangle-codebase` (D1–D7, commit `5011441`), aprovado pelo `reviewer` (`APROVADO COM TESTE MANUAL PENDENTE`, **450 testes verdes**, Graphify atualizado) e validado no emulador (`emulator-5554`, API 37), e ativada a compressão/minificação R8 no build `release` (2,86 MB vs 33,52 MB no `debug`). Aguarda apenas teste físico no Motorola (`testes/roteiro-motorola.md`, seção G).

## Resumo do `/untangle-codebase` (D1–D7)
- **Código morto removido:** template KMP (`Greeting*`, `Platform*`, `SharedCommonTest`, `SharedLogicAndroidHostTest`), resquícios pós-`PAUSAR(false)` (`pausaLiberada`, `minutosPausa`, `para_pausar`), `Operacao.RELIGAR_VPN`, parâmetro `antes` de `vpnDesligadaPeloApp()`, `carregando` de `RodapeAcao` e `app != AppAlvo.TIKTOK` redundante em `Saude.kt`.
- **Unificações estruturais:** `observarFiltro` em `sites/Sites.kt`, `INTERVALO_AVISO_MS` compartilhado com `Notificacoes.kt`, `u16` em `DnsPacote.kt`/`IpUdpPacote.kt`, `MAX_FAIXAS = 10`, `ESCALA_FONTE_EMPILHAR = 1.3f`, `cadaSegundo(intervaloMs)` e `TelaDivulgacao(...)` em `Componentes.kt`, constantes ARGB `INVERSE_*` em `Tema.kt`, `registrarQuedaVpn` compartilhada (`DnsVpnService` + `BootReceiver`, removendo `concluirEsqueci` redundante), `aplicarMudancaSites` e `registrarReceiver` em `BloqueioAccessibilityService.kt`, `strings()`/`gravarStrings()` em `Preferencias.kt`, `gerenteComCanal`/`notificacaoBase` em `Notificacoes.kt`, `offsetFusoMinLocal`/`versaoDoPacote` em `SistemaAndroid.kt`.
- **5 defeitos sutis corrigidos:** `conflitoDns` em `Ajustes.kt`, `estado.voltar()` limpando `dnsEmConfiguracao` no Voltar do sistema em `App.kt`, `firstOrNull()?.dias` em `QuandoBloquear.kt`, `Fluxo.voltarParaSites()` em `Sites.kt`, e singular `pausa_resta_uma` (`"Resta 1 hoje"` / `"1 left today"`).
- **Testes (por último):** criados helpers `RecursosTeste.lerStringsXml` e `Fixtures.arvoreLimpa`, removidos testes de template/duplicados/tautológicos (`459 → 450` testes preservando 100% da cobertura de `RN-01`..`RN-63`), removida reflexão em `aoMudarDns` via `RedeDeTeste.entregarDnsPrivado(context, null)` e tornada determinística a asserção de `BootReceiver` em `DnsVpnServiceTest`.

## Validado no emulador (API 37)
- Instalação sobre dados existentes sem limpar `SharedPreferences` (`2 items blocked · sites protected by VPN`), abertura da `FolhaPausa`, `GuiaDns` com botão Voltar do sistema e `logcat` sem erros (`AndroidRuntime:E` vazio).

## Próximo passo
1. Usuário: `testes/roteiro-motorola.md`, seção **G** (e itens pontuais pendentes das seções A/D/E/F).

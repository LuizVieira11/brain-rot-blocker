# Etapa 10 — onde parou (2026-12-14)

Implementada, revisada (`APROVADO COM TESTE MANUAL PENDENTE`, 447 testes verdes, Graphify atualizado) e validada no emulador (`emulator-5554`, API 37). Aguarda apenas teste físico no Motorola e commit quando o usuário pedir.

## Validado no emulador (API 37)
- Divulgação da VPN, consentimento do sistema (`VpnService.prepare`), `DnsVpnService` rodando com `foregroundServiceType="systemExempted"` sem `SecurityException`/`IllegalStateException`, criação de `tun0` (`10.111.222.1/32` + `fd00:111:222::1/128`, DNS `10.111.222.2` / `fd00:111:222::2`).
- `TelaVpn` atualizando automaticamente ao ligar e desligar a VPN.
- Navegação real via DoT (`https://wikipedia.org` carregou normalmente no Chrome) e Lista pessoal (`example.com` bloqueado com `DNS_PROBE_FINISHED_NXDOMAIN`).
- Conflito com DNS Privado estrito detectado e exibido na `TelaVpn`; layout da Lista pessoal em `font_scale 2.0` empilhado sem cortes.
- Desligamento e religamento da VPN após tráfego TLS ativo com `logcat` limpo (zero `NetworkOnMainThreadException` ou outros crashes).

## Bugs reais encontrados no emulador e corrigidos com regressão TDD
1. `ClienteDoT` criava `Socket()` sem `bind(null)`, deixando o FD nativo ausente e fazendo `VpnService.protect()` retornar `false` (causando `SERVFAIL` geral). Corrigido com `Socket().apply { bind(null) }` dentro do `try`.
2. `ClienteDoT.fechar()` fechava `SSLSocket` na thread principal em `DnsVpnService.onDestroy()` / `recarregarConfig()`, disparando `NetworkOnMainThreadException` no Conscrypt (envio de `close_notify`). Corrigido despachando `close()` em thread daemon `"DoTClose"`.

## Próximo passo
1. Usuário: `testes/roteiro-motorola.md`, seção F (incluindo Android 9 se disponível, tempo de carga de 10 sites, app de banco, bateria, `onRevoke` com outra VPN, `BOOT_COMPLETED` e tema claro/pt-BR).

## Não testado no emulador
- Aparelho Android 9 (API 28), medição de tempo de carga de 10 sites, compatibilidade com app de banco, consumo de bateria em uso prolongado, `onRevoke` por outra VPN no sistema, reinício (`BOOT_COMPLETED`) com VPN sempre ativa, tema claro e idioma português nas telas novas.

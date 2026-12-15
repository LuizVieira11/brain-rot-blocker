# Etapa 11 — onde parou (2026-12-15)

Implementada, revisada (`APROVADO COM TESTE MANUAL PENDENTE`, 458 testes verdes, Graphify atualizado) e validada no emulador (`emulator-5554`, API 37). Aguarda apenas teste físico no Motorola (`testes/roteiro-motorola.md`, seção G) e commit quando o usuário pedir.

## O que foi entregue (7 ajustes aprovados + pausa dentro da cota sem senha)
1. **Setup sequencial da VPN (`TelaVpn`):** quando desligada, exibe cartão `warningContainer` + apenas `Ligar VPN`; opções seguintes aparecem só após ligar.
2. **Tabela de pausas (`FolhaPausa`):** 3 linhas selecionáveis em `Grupo` (`5 min`, `15 min`, `30 min`) com `RadioButton` e saldo em algarismos tabulares à direita (empilha em `fontScale > 1.3f`).
3. **Aviso de 1 min restante (Pausa `RN-27` e Limite `RN-24`):** mensagem em tela + notificação única (`IMPORTANCE_DEFAULT`).
4. **Modo claro menos branco (`Tema.kt`):** neutros ajustados (`#F2F4F9`, `#E4E8F2`...) em conformidade WCAG AA.
5. **Notificação de administrador desativado (`AdminReceiver.onDisabled`):** notifica no sistema além do Histórico (`RN-45`).
6. **DNS Privado verificado obrigatório + cooldown/timeout de 1 min (`GuiaDns`, `RN-52`, `RN-53`, `RN-58`):** `Continuar` só habilita e só grava `DNS_PRIVADO` após `VERIFICADO`; notificações de sites com `timeoutAfter = 60_000` e cooldown de 1 min (inclusive ao bloquear navegador pela `RN-58`).
7. **VPN local + DNS Privado estrito (`RN-56`, `RN-58`, `RN-63`):** aviso no Início e `TelaVpn` (contorno + lentidão), `RN-58` bloqueia navegadores com senha e libera ao voltar para Automático ou Desligado.
8. **Pausa dentro da cota sem senha (`RN-27`, `RN-41`):** `Operacao.PAUSAR(false)` — pausar dentro das pausas permitidas não pede senha; aumentar a cota ou ligar "Sem limite" nos Ajustes continua pedindo.

## Validado no emulador (API 37)
- Modo claro em Início e Sites (separação visual clara entre `#F2F4F9` e `#E4E8F2`).
- `FolhaPausa` em tabela de 3 linhas no modo 100% e empilhada em `font_scale 2.0` sem cortes.
- `GuiaDns` com botão `Continue` desabilitado (`enabled=false`) antes de `Verify`, preservando configuração ao voltar.
- `TelaVpn` sequencial quando desligada (cartão de aviso + apenas `Turn on VPN`).
- `logcat` sem crashes (`AndroidRuntime:E` vazio).

## Próximo passo
1. Usuário: `testes/roteiro-motorola.md`, seção **G**.

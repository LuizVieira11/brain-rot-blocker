# Memória do projeto — BrainRotBlocker

## Estado atual (2026-12-15)
- Etapas 0 a 11 commitadas (`b77746b`, Etapa 11 com pausa livre de senha e 459 testes). Refactor completo (`/untangle-codebase`, D1–D7) implementado, revisado e aprovado pelo `reviewer` (**450 testes verdes**, 0 falhas/erros/ignorados, Graphify atualizado: `2201 nodes, 5638 edges, 126 communities`) e validado no emulador API 37 (sem limpar `SharedPreferences`). Aguarda teste físico no Motorola (`testes/roteiro-motorola.md`, seção G) e commit do refactor quando o usuário pedir.
- Só sobraram as chaves de debug `exportar_arvore` e `simular_quebra`; o resto é pelas telas.

## Arquivos
- `etapas.md` — detalhamento e status das etapas 0 a 11.
- `sonda-instagram.md` — IDs e eventos vistos no aparelho.
- `politicas.md` — Play e Android 17.
- `convencoes.md` — build, testes e padrões.
- `armadilhas.md` — o que já custou tempo e erros de lógica.
- `decisoes.md` — decisões do usuário com o porquê.
- `handoff/etapa-11.md` — teste no Motorola pendente (`etapa-10.md`, `etapa-9.md` e `etapa-8.md`: anteriores).

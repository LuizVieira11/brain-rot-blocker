# Memória do projeto — BrainRotBlocker

## Estado atual (2026-12-13)
- Etapas 0 e 1 feitas e commitadas. Etapa 2 (Shorts) aprovada e commitada. Etapa 3 (aba Reels) commitada (70 testes). Etapa 4 (RN-09) commitada (103 testes). Etapa 5 commitada (147 testes). Etapa 6 commitada (216 testes). Etapa 7 commitada (260 testes). Em 2026-12-13 o usuário informou que o teste no Motorola das Etapas 2 a 7 passou. Etapa 8 (senha, admin, histórico) commitada (a3b2f22, 333 testes), falta Motorola. Ajuste RN-42 (trocar/remover senha sempre pede) e RN-27 (pausas configuráveis) commitado (355 testes), falta Motorola. Etapa 9 (DNS Privado e navegadores) implementada (396 testes, emulador), aprovada pelo reviewer e commitada; falta Motorola.
- Só sobraram as chaves de debug `exportar_arvore` e `simular_quebra`; o resto é pelas telas.

## Arquivos
- `etapas.md` — detalhamento e status das etapas 0 a 10.
- `sonda-instagram.md` — IDs e eventos vistos no aparelho.
- `politicas.md` — Play e Android 17.
- `convencoes.md` — build, testes e padrões.
- `armadilhas.md` — o que já custou tempo e erros de lógica.
- `decisoes.md` — decisões do usuário com o porquê.
- `handoff/etapa-9.md` e `etapa-8.md` — teste no Motorola pendente (`etapa-7.md`: pendências do usuário; `etapa-6.md`: limites conhecidos).

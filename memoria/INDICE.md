# Memória do projeto — BrainRotBlocker

## Estado atual (2026-12-14)
- Etapas 0 a 9 feitas, aprovadas no Motorola e commitadas (`c3fd6f2`, 396 testes). Etapa 10 (VPN local de DNS) implementada, validada no emulador API 37 (DoT real + Lista pessoal + desligar/religar sem crashes) e aprovada pelo reviewer (**447 testes**, Graphify atualizado); falta Motorola (`handoff/etapa-10.md`) e commit quando o usuário pedir.
- Só sobraram as chaves de debug `exportar_arvore` e `simular_quebra`; o resto é pelas telas.

## Arquivos
- `etapas.md` — detalhamento e status das etapas 0 a 10.
- `sonda-instagram.md` — IDs e eventos vistos no aparelho.
- `politicas.md` — Play e Android 17.
- `convencoes.md` — build, testes e padrões.
- `armadilhas.md` — o que já custou tempo e erros de lógica.
- `decisoes.md` — decisões do usuário com o porquê.
- `handoff/etapa-10.md` — teste no Motorola pendente (`etapa-9.md` e `etapa-8.md`: teste feito, limites e decisões em aberto; `etapa-7.md`: pendências do usuário; `etapa-6.md`: limites conhecidos).

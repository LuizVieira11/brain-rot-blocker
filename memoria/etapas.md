# Etapas de desenvolvimento

Ordem aprovada em 2026-12-10: do mais simples ao mais difícil. Entrega, testes e roteiro resumidos estão na seção 7 da spec; casos por regra, na seção 8. Aqui ficam as tarefas, o que cada etapa precisa e quando está pronta.

Toda etapa: planner → aprovação → executioner → reviewer, TDD, gate do `CLAUDE.md`, teste manual no aparelho e aprovação do usuário antes da próxima.

## Etapa 0 — Leituras e sonda (sem código) — feita em 2026-12-10, aguarda decisão de seguir (ver `politicas.md` e `sonda-instagram.md`)
- Ler answer/18100766 (`isAccessibilityTool`) e confirmar Android 17 com Proteção Avançada. Pode invalidar o produto.
- Sonda da RN-09, no aparelho: `uiautomator dump` do visualizador do Instagram antes e depois de passar de vídeo; ver se algo muda na árvore ou se há evento de rolagem.
- Precisa: aparelho do usuário com depuração USB e Instagram logado. Os dumps têm conteúdo pessoal: não versionar sem limpar.
- Pronta quando: resultado das duas leituras e da sonda registrado e usuário decidiu seguir.

## Etapa 1 — App inteiro (TikTok, YouTube, Instagram) — feita em 2026-12-10, testada no aparelho (Android 17); falta provar o encerramento do processo no 9 a 13 (emulador)
- `android-minSdk` 28 em `gradle/libs.versions.toml`.
- `shared`: catálogo (RN-01), `Recurso`/`Alvo`/`Acao`, `decidir` mínimo (sempre ligado, configuração fixa), texto da mensagem.
- `androidApp`: serviço de Acessibilidade, `<queries>`, mensagem sobreposta (RN-15), `killBackgroundProcesses` só no 9 a 13 (RN-07).
- Sem telas: o serviço é ligado à mão nas configurações.
- Atenção: YouTube pode ficar em miniatura (picture-in-picture) ao ir para a tela inicial.
- Pronta quando: abrir TikTok ou Lite cai na tela inicial com a mensagem.

## Etapa 2 — Shorts do YouTube — aprovada pelo reviewer em 2026-12-12; testada no Motorola em 2026-12-13
- Exportar árvore no build debug; gravar fixtures reais (aba, feed, busca, link, início, vídeo comum).
- `NoTela`, `classificar` para YouTube, ação voltar com repetição e intervalo (RN-06).
- Precisa: aparelho com YouTube (IDs de view não confirmados).
- Pronta quando: nenhum caminho abre o player de Shorts e vídeo longo continua tocando.

## Etapa 3 — Aba Reels — aprovada e commitada em 2026-12-12; testada no Motorola em 2026-12-13
- Fixtures do Instagram: aba Reels, feed, Direct, perfil, stories, busca.
- Classificador do Instagram e saída da aba (RN-08).
- Pronta quando: a aba sai ao entrar e o resto do Instagram funciona.

## Etapa 4 — Um vídeo por vez — implementada em 2026-12-12, commitada (103 testes), testada no Motorola em 2026-12-13
- Máquina de estados pura: primeiro item liberado; troca de item → voltar (RN-09).
- Depende da sonda da Etapa 0 e das fixtures da Etapa 3.
- Pronta quando: vídeo do Direct, Explorar, perfil e feed toca e não passa.
- Se for inviável: parar e levar alternativas ao usuário (muda a spec).

## Etapa 5 — Explorar e "Para você" — aprovada pelo reviewer em 2026-12-12 (147 testes) e commitada, testada no Motorola em 2026-12-13
- Modo "Só busca": tocar no campo de busca (`CLICAR`); voltar da busca sai. "Bloquear tudo": sai ao entrar (RN-10).
- "Para você": tocar em "Seguindo", senão voltar (RN-11). Depende do idioma do Instagram.
- Pronta quando: dá para buscar um amigo no "Só busca" sem navegar pela grade.

## Etapa 6 — Tempo e decisão — implementada em 2026-12-12 (215 testes, emulador M1 a M6), aprovada e commitada (216 testes); testada no Motorola em 2026-12-13
- Tudo puro em `shared`: modos, faixas, limite diário, pausa, TMA, ajuste suspeito, detecção quebrada.
- Pronta quando: RN-20 a RN-31, RN-13 e RN-16 testados e conferidos no aparelho com configuração fixa.

## Etapa 7 — Persistência e telas — aprovada em 2026-12-13 (260 testes) e commitada, testada no Motorola em 2026-12-13
- `SharedPreferences`, divulgação, permissões, "o que bloquear", "quando", Início, tema, idioma.
- Confirmar inversão de strings (inglês em `values`, pt em `values-pt`).
- Pronta quando: primeiro uso completo em pt e en, claro e escuro.

## Etapa 8 — Senha, administrador e histórico — aprovada pelo reviewer em 2026-12-13 (333 testes), Motorola ok em 2026-12-14 (`handoff/etapa-8.md`)
- RN-40 a RN-46. Medir o PBKDF2 no aparelho mais fraco.

## Etapa 9 — DNS Privado e navegadores — implementada em 2026-12-13 (396 testes, emulador), aprovada pelo reviewer, Motorola ok em 2026-12-14 (`handoff/etapa-9.md`)
- RN-50 a RN-54, RN-58, RN-59. Sem serviço novo. Depende da senha.

## Etapa 10 — VPN local de DNS — implementada em 2026-12-14 (447 testes, emulador API 37), aprovada pelo reviewer, falta Motorola (`handoff/etapa-10.md`)
- RN-55 a RN-57. Parser DNS, cache TTL, lista pessoal, DoT (porta 853), `DnsVpnService` (`systemExempted`), `BootReceiver`. Falta medir lentidão (10 sites), bateria, app de banco e Android 9 no aparelho.

## Etapa 11 — Correções e ajustes (Rodada 1) — implementada em 2026-12-15 (`handoff/etapa-11.md`)
- RN-24, RN-27, RN-45, RN-52, RN-53, RN-56, RN-58, RN-63 e DESIGN 2.1, 2.4, 5.5, 5.6. Falta validação manual no Motorola (Seção G do roteiro).

## Etapa 11 — Correções e ajustes — criada em 2026-12-13
Reúne o que o usuário apontar no uso. Posição na ordem em aberto. Antes de codar item que mude regra: texto na spec com o "sim" dele.
- Senha por item (sugestão do usuário em 2026-12-13): escolher quais bloqueios a senha protege e quais não (ex.: TikTok e Instagram com senha, Shorts livre; ou só conteúdo adulto). Muda a RN-41; desenhar o modelo de configuração antes.

# CLAUDE.md — BrainRotBlocker

## Visão
App Android que bloqueia vídeo curto de rolagem infinita (TikTok, Reels do Instagram, Shorts do YouTube) e sites maliciosos ou adultos no celular. O usuário abre, gera um bloqueio e pronto. Um conhecido pode definir uma senha para que quem está se controlando não consiga desativar.
Referência de produto: ShortStop. Kotlin Multiplatform + Compose Multiplatform (`:androidApp` + `:shared`), pacote `com.luizvieira11.brainrotblocker`.

## Fonte da verdade
- `spec/ESPECIFICACAO.md`: produto, regras de negócio (`RN-xx`), modelo de dados, permissões, etapas e testes.
- `DESIGN.md`: sistema visual.
- `memoria/INDICE.md`: estado atual. Leia no início da sessão.

### Especificação congelada
Depois de aprovada, **ninguém edita `spec/ESPECIFICACAO.md` nem `DESIGN.md`** sem permissão explícita do usuário. Só há dois motivos para propor mudança: funcionalidade nova pedida, ou mudança de lógica descoberta no caminho. Nos dois casos: mostre o texto proposto, espere o "sim", então edite a spec, depois o teste, depois o código. Se código e spec divergirem, pare e pergunte.

## Perguntar, não assumir
Dúvida de produto, regra, permissão Android ou escopo: pergunte. Só decida sozinho quando o usuário pedir.

## Subagentes (obrigatório em todo desenvolvimento)
A sessão principal orquestra e conversa com o usuário. O trabalho vai para os agentes **globais** de `~/.claude/agents/` (`planner`, `explorer`, `executioner`, `reviewer`). Não use `general-purpose` no lugar deles nem crie cópias no projeto. Eles não editam fora do seu papel: o que o `planner` entregar, a sessão principal grava.

| Fase | Agente | Observação |
|---|---|---|
| Pesquisar | `explorer` | Código e internet. `planner`, `executioner` e `reviewer` lançam o `explorer` para pesquisa ampla; se não conseguirem, devolvem o pedido à sessão principal. |
| Planejar | `planner` | Não edita código. Entrega o plano com o plano de testes e os `RN` cobertos. |
| Executar | `executioner` | Só plano aprovado. |
| Revisar | `reviewer` | Roda a validação por conta própria e emite APROVADO ou REPROVADO. |

Fluxo: planner → usuário aprova → executioner → reviewer → usuário decide → (se reprovado) planner.
Se um subagente não conseguir lançar outro, ele devolve o que precisa e a sessão principal lança.

## Desenvolvimento em etapas
Uma etapa da spec por vez. Cada etapa termina com testes verdes, `assembleDebug` verde e um roteiro de teste manual no aparelho. A próxima só começa com aprovação do usuário.

## TDD
1. Escreva o teste, rode e veja falhar pelo motivo certo (comportamento ausente, não erro de compilação).
2. Implemente o mínimo para passar.
3. Todo `RN` tem pelo menos um teste citando o código no nome ou em comentário.
4. **Todo bug encontrado ganha um teste de regressão** antes da correção.
5. Erro de lógica: registre em `memoria/armadilhas.md` (sintoma, causa, como evitar).
6. **Teste não muda para o código passar.** Se falha, corrija o código. Única exceção sem aprovação: erro claro de sintaxe ou semântica no próprio teste (explique antes de mudar). Mudança de regra segue "Especificação congelada". Nunca apague, comente ou use `@Ignore`.

## Gate obrigatório
Toda feature ou teste novo termina com:

```powershell
.\gradlew.bat :androidApp:assembleDebug :androidApp:testDebugUnitTest :shared:testAndroidHostTest --console=plain
```

- Tem que terminar em `BUILD SUCCESSFUL`. Se falhar, investigue a causa raiz e corrija; não entregue nem pule tarefa (`-x`, filtro de teste).
- Rode em primeiro plano com `timeout` de 600000 ms. Não rode dois Gradle ao mesmo tempo. Nunca `-q`.
- Tarefas `UP-TO-DATE` não rodaram: use `--rerun-tasks` quando precisar de prova.
- Informe a última linha, o código de saída e o total de testes, falhas e ignorados (somando `shared/build/test-results/testAndroidHostTest/` e `androidApp/build/test-results/testDebugUnitTest/`).

## Código
- `:androidApp`: casca Android e tudo que depende do sistema (serviços, permissões, receivers).
- `:shared/commonMain`: UI Compose, estado e regras puras, sem `android.*`. Regra de negócio que der para testar sem aparelho mora aqui.
- Detecção de telas de outros apps fica isolada atrás de funções puras testáveis; IDs de view mudam a cada versão deles.
- Sem camada, abstração ou dependência sem necessidade. Biblioteca nova em `gradle/libs.versions.toml` exige aprovação.
- Strings visíveis em `composeResources`.

## Interface (detalhes em `DESIGN.md`)
- Somente retrato. Modo claro e escuro.
- Gradiente principal azul.
- Ícones Material Symbols (Google) como vetor em `composeResources`. **Nenhum emoji**, em UI, strings ou notificações.
- Nada genérico de template de IA. Alvos de toque ≥ 48dp e `contentDescription` nos ícones.

## Privacidade e segurança
- Dados ficam no aparelho; nada do que a pessoa navega ou assiste é enviado para fora.
- Senha de controle nunca em texto puro nem em log.

## Git
Commit e push só quando o usuário pedir.

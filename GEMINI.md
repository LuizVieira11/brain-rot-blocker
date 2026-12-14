# GEMINI.md — BrainRotBlocker

> Leia este arquivo inteiro e o `CLAUDE.md` no início de cada conversa e antes de planejar, editar ou rodar comandos. **As regras do projeto estão no `CLAUDE.md` e valem para você por completo.** Aqui ficam só as diferenças do Gemini/Antigravity. Se os dois divergirem, pare e avise.

@./CLAUDE.md

## Regras que nunca podem ser esquecidas
- `spec/ESPECIFICACAO.md` e `DESIGN.md` só mudam com permissão explícita do usuário.
- Na dúvida, pergunte. Não assuma.
- TDD. Bug ganha teste de regressão. Teste não muda para o código passar (única exceção: erro claro de sintaxe ou semântica no próprio teste).
- Toda feature ou teste novo termina com `BUILD SUCCESSFUL`:
  `.\gradlew.bat :androidApp:assembleDebug :androidApp:testDebugUnitTest :shared:testAndroidHostTest --console=plain; echo "EXITCODE=$LASTEXITCODE"`
- Nada de emojis na interface. Somente retrato, claro e escuro, gradiente azul.
- Sem `git commit` ou `git push` sem pedido.

## Subagentes
Sempre use subagentes (`~/.gemini/config/agents`: `planner`, `explorer`, `executioner`, `reviewer`), no fluxo da seção "Subagentes" do `CLAUDE.md`.
Não está confirmado que um subagente definido em arquivo consiga lançar outro no Antigravity. Se não conseguir, o subagente devolve a lista do que precisa explorar e o agente principal lança o `explorer` e repassa o resultado.

## Modos
- **PLANEJAR** (padrão para "planeje"): somente leitura.
- **EXECUTAR** (só quando o usuário escrever `EXECUTAR`): implemente o plano aprovado, sem ampliar o escopo.

## Comandos
- Nunca contorne um comando bloqueado ou pendente de aprovação por outro caminho; pare e avise.
- Colete o resultado do Gradle só no fim (`BUILD SUCCESSFUL`/`BUILD FAILED`).

# Convenções

- Gate, TDD e fluxo de agentes: `CLAUDE.md`.
- Versões: `gradle/libs.versions.toml`.
- Relatórios de teste: `shared/build/test-results/testAndroidHostTest/`.
- Agentes: só os globais de `~/.claude/agents/` (ver `decisoes.md`).
- TDD (só testes): `.\gradlew.bat :shared:testAndroidHostTest --console=plain`. Os testes de `commonTest` rodam nessa tarefa e entram no gate.
- O console do Gradle só mostra `AssertionError at Arquivo.kt:N`; o `expected/but was` está no XML de `shared/build/test-results/testAndroidHostTest/`.

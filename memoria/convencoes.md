# Convenções

- Gate, TDD e fluxo de agentes: `CLAUDE.md`.
- Versões: `gradle/libs.versions.toml`.
- Relatórios de teste: `shared/build/test-results/testAndroidHostTest/` e `androidApp/build/test-results/testDebugUnitTest/` (Robolectric, só o que depende do Android).
- Agentes: só os globais de `~/.claude/agents/` (ver `decisoes.md`).
- TDD (só testes): `.\gradlew.bat :shared:testAndroidHostTest --console=plain`. Os testes de `commonTest` rodam nessa tarefa e entram no gate.
- O console do Gradle só mostra `AssertionError at Arquivo.kt:N`; o `expected/but was` está no XML de `shared/build/test-results/testAndroidHostTest/`.
- Capturar árvore (só debug): `adb shell run-as <pacote> touch files/exportar_arvore` e reinstalar o APK; o serviço passa a gravar `files/arvore.xml` e não bloqueia nada.
- Puxar com `adb exec-out run-as <pacote> cat files/arvore.xml` e conferir a tela por screenshot; no fim, apagar a chave, `files/arvore.xml` e `files/eventos.txt` (rolagens, RN-09) e reinstalar. Conferir com `ls files` depois de reinstalar: o serviço antigo pode regravar antes.
- Antes de versionar: trocar `/(text|content-desc|hint)=("[^"]*"|'[^']*')/g` por `$1=""` (os dois tipos de aspas) e conferir que `grep -lE "(text|content-desc|hint)=(\"[^\"]|'[^'])" *.xml` não lista nada. Fixtures em `shared/src/androidHostTest/resources/fixtures/<app>/<versão>/`.
- `uiautomator dump` derruba os serviços de acessibilidade enquanto roda: fazer por último.
- Emulador, chaves de debug em `files/` (lidas ao conectar o serviço): `exportar_arvore`, `simular_quebra`. O resto é pelas telas. Estado em `shared_prefs/config.xml`, `tempo.xml`, `saude.xml`, `senha.xml` e `historico.xml` (apagar com o serviço desligado e o processo parado). Desativar o administrador do dispositivo antes de desinstalar ou limpar dados. Hora e fuso: `cmd alarm set-time <ms>` e `set-timezone <Olson>` com `auto_time`/`auto_time_zone` em 0.
- Emulador: mudar a hora à mão marca "suspeito" por 24 h de TMA (limite diário só zera depois de 20 h); testar limite e pausa antes, ou apagar `tempo.xml`. Idioma do sistema só muda pela tela (`am start -a android.settings.LOCALE_SETTINGS`); bateria sem restrição: `dumpsys deviceidle whitelist +<pacote>` (desfazer com `-`).
- Teste que depende de horário: conferir data e hora (aparelho e PC), janelas curtas (início em 1 a 2 min) e, com o usuário ausente, nada que peça permissão. Vale também para subagentes (motivo em `decisoes.md`, 2026-12-13).

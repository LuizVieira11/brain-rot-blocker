# Armadilhas

Formato: sintoma, causa, como evitar. Inclui erros de lógica encontrados no código.

- Fechar outro app do segundo plano: não dá para app comum no Android 14+ (`killBackgroundProcesses` só mata o próprio app, ver doc de `ActivityManager`). Bloqueio de app inteiro = mandar para a tela inicial a cada abertura.

- 2026-12-10: `python` não está instalado nesta máquina (só o atalho da Microsoft Store); para scripts use `node`.
- 2026-12-10: `uiautomator dump` falha com "could not get idle state" em tela com vídeo tocando. Causa: a tela nunca fica parada. Usar `dumpsys activity top` (IDs) e `uiautomator events` (eventos). Toque longo para pausar abre o menu de legendas.
- 2026-12-10: `adb` no Git Bash converte `/sdcard/...`. Usar `export MSYS_NO_PATHCONV=1`; o `adb` fica em `%LOCALAPPDATA%\Android\Sdk\platform-tools`.
- 2026-12-10: `getString` da compose-resources não roda em teste de host. Causa: no Android chama `Resources.getSystem()`, que é stub. Testar o texto lendo o `strings.xml` (ver `MensagemTest`).

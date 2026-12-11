# Armadilhas

Formato: sintoma, causa, como evitar. Inclui erros de lógica encontrados no código.

- Fechar outro app do segundo plano: não dá para app comum no Android 14+ (`killBackgroundProcesses` só mata o próprio app, ver doc de `ActivityManager`). Bloqueio de app inteiro = mandar para a tela inicial a cada abertura.

- 2026-12-10: `python` não está instalado nesta máquina (só o atalho da Microsoft Store); para scripts use `node`.

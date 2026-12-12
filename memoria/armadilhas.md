# Armadilhas

Formato: sintoma, causa, como evitar. Inclui erros de lógica encontrados no código.

- Fechar outro app do segundo plano: não dá para app comum no Android 14+ (`killBackgroundProcesses` só mata o próprio app, ver doc de `ActivityManager`). Bloqueio de app inteiro = mandar para a tela inicial a cada abertura.

- 2026-12-10: `python` não está instalado nesta máquina (só o atalho da Microsoft Store); para scripts use `node`.
- 2026-12-10: `uiautomator dump` falha com "could not get idle state" em tela com vídeo tocando. Causa: a tela nunca fica parada. Usar `dumpsys activity top` (IDs) e `uiautomator events` (eventos). Toque longo para pausar abre o menu de legendas.
- 2026-12-10: `adb` no Git Bash converte `/sdcard/...`. Usar `export MSYS_NO_PATHCONV=1`; o `adb` fica em `%LOCALAPPDATA%\Android\Sdk\platform-tools`.
- 2026-12-10: `getString` da compose-resources não roda em teste de host. Causa: no Android chama `Resources.getSystem()`, que é stub. Testar o texto lendo o `strings.xml` (ver `MensagemTest`).
- 2026-12-11: mensagem quase invisível nos resultados da busca. Causa: ler a árvore do YouTube leva 250 a 900 ms e travava a thread principal no meio do fade. A leitura roda em `HandlerThread`; ação e janela ficam na principal.
- 2026-12-11: leitura feita logo depois do voltar ainda via o player e voltava de novo (saía da tela de origem). Causa: a árvore demora a assentar. Descartar com `leituraVale` (`ASSENTAMENTO_MS`) e reler depois de `INTERVALO_MINIMO_ACAO_MS`.
- 2026-12-11: tirar `flagIncludeNotImportantViews` para acelerar a leitura faz sumir os IDs `reel_*` e o Short toca. Manter a flag.
- 2026-12-11: fixture com `content-desc` entre aspas simples (valor com aspas duplas) escapou da limpeza. Causa: regex só com aspas duplas. Evitar: regex com os dois tipos de aspas e o teste-guarda RN-14 das fixtures.
- 2026-12-12: ler a árvore inteira do YouTube leva centenas de ms a segundos; buscar só os IDs baixou a mediana na rolagem do início de 1209 para 85 ms, mas a busca continua lenta com o YouTube abrindo ou tocando vídeo. Não supor que uma leitura é rápida.
- 2026-12-12: releitura depois do voltar atrasava cerca de 1,2 s. Causa: evento durante uma leitura agendava outra (`ultimaLeituraMs` marcado no começo) e ela ocupava a única thread. Evitar: não agendar durante leitura; marcar o fim.
- 2026-12-12: YouTube a frio responde à consulta de Acessibilidade em 1,6 a 2,2 s (a thread principal dele atende); o serviço não encurta isso.
- 2026-12-11: conta do YouTube com limite diário de Shorts esconde a prateleira e o player; conferir antes de capturar ou testar.

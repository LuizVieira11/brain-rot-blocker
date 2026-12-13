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
- 2026-12-12: log do serviço vazio logo depois de tocar numa tela recém-aberta. Causa: a primeira leitura do Instagram a frio levou cerca de 3 s. Esperar (`adb shell sleep`) antes de concluir que não agiu; `logcat -c` antes e ler sem `-t`.
- 2026-12-12: toque na posição da barra de abas abriu os comentários. Causa: no visualizador de Reel não há barra e ali fica `comment_composer_text_view` (y 2764 a 2908). Conferir a tela por screenshot antes de tocar.
- 2026-12-12: `am force-stop` no Instagram reabre os avisos de "novo aparelho" (notificações e localização) antes do feed. Fechar com voltar.
- 2026-12-12: no emulador, deslizes curtos (`input swipe 672 2000 672 700 250` ou 150 ms) quase sempre voltam sem passar o Reel. Usar `input swipe 672 2300 672 250 600`. O deslize que volta também gera `ViewPager` com `dy != 0`.
- 2026-12-12: `dumpsys accessibility` logo após `adb install -r` mostra o serviço em "Crashed services". É transitório; conferir de novo alguns segundos depois.
- 2026-12-12: o 2º Reel tocava se uma leitura lenta começada antes do deslize terminasse depois dele (RN-09). Causa: `sair` consumia a troca pendente com a tela antiga. Evitar: evento que uma leitura precisa ver leva o instante, e só a leitura começada depois o consome (`lerVideo`).
- 2026-12-12: troca pendente sem prazo bloqueava um vídeo aberto muito depois. Causa: sem leitura depois dela (raiz nula, evento no mesmo ms do início) nada a apagava, e o auxiliar de teste repetia a lógica antiga. Evitar: estado pendente tem prazo (`PRAZO_TROCA_MS`) e o teste chama a mesma função do serviço.
- 2026-12-12: todo estado no serviço vence pelo tempo desde a última observação, nunca por uma leitura futura que pode não vir. Sintoma: trocado preso após Voltar com releitura de raiz nula bloqueava o 1º vídeo horas depois. Evitar: vencerTrocado (RN-09).
- 2026-12-12: `sdkmanager` saiu com código 0 sem instalar nada. Causa: foi substituído pela Android CLI, com outra sintaxe. Usar `cmdline-tools/latest/bin/android.exe --no-metrics sdk install system-images/android-33/google_apis_playstore/x86_64` e conferir a pasta.
- 2026-12-12: serviço (re)ligado com o Instagram parado na tela não faz nada. Causa: sem evento não há leitura. Ao testar, reabrir o app (início e ícone) depois de reinstalar.
- 2026-12-12: a grade do Explorar só tem `grid_card_layout_container` depois de carregar (antes é esqueleto) e `explore_action_bar` some na rolagem. Reconhecer por `search_tab` selecionado + grade.
- 2026-12-12: o app podia tocar num menu aberto pela pessoa (RN-11). Causa: o toque no logo ou em "Seguindo" continuava valendo depois de recusado, do logo sumir ou do menu fechar. Evitar: permissão para mexer na tela tem janela curta (`PRAZO_MENU_MS`) e acaba quando o alvo some.
- 2026-12-12: fora dos pacotes monitorados `rootInActiveWindow` vem nulo, então a leitura do tique não chega a `sair`. Sintoma: tempo na tela inicial (até 30 s) contado no limite. Causa: a base da amostra sobrevivia. Evitar: raiz nula apaga a base (`esquecerVisita`); estado "em app-alvo" tem prazo (`PRAZO_ALVO_MS`).
- 2026-12-12: `settings delete` seguido na hora de `settings put` de `enabled_accessibility_services` não religa o serviço (mesmo PID, chaves de debug sem aplicar). Esperar `adb shell sleep 3` entre os dois.
- 2026-12-12: YouTube em tela cheia não mostra nenhum ID conhecido (fica DESCONHECIDA). Para a RN-13 só importa se, numa versão nova, a pessoa nunca passar por uma tela reconhecida antes.
- 2026-12-12: a conversa do Direct sai preta no `screencap` (janela protegida); a árvore de acessibilidade vem normal.
- 2026-12-13: `AccessibilityServiceInfo.packageNames` nulo ou vazio vale para todos os pacotes (AOSP `AbstractAccessibilityServiceConnection`). Evitar: sempre `filtroDePacotes`, que sobra o próprio app (RN-12, RN-14).
- 2026-12-13: nas strings da compose-resources o conversor só trata `\n`, `\t` e `\uXXXX`, então aspas e apóstrofos vão crus (aspas a conferir na tela O3, Parte D); nas de `androidApp/res`, com barra invertida.
- 2026-12-13: `Preferencias.gravar` faz `clear()`; `tempo` só muda lendo com `tempoAtual()` e gravando na thread principal sem suspensão, senão o serviço apaga a pausa feita pela tela.
- 2026-12-13: com fonte a 200%, dois botões lado a lado quebravam a palavra no meio (O3). Evitar: empilhar com `fontScale > 1.3` (DESIGN 6) e conferir as telas com `font_scale 2.0`.
- 2026-12-13: `uiautomator dump` falha com "null root node" e um auxiliar que lê o XML antigo mostra a tela anterior. Conferir por `screencap`.
- 2026-12-13: depois de apagar `simular_quebra` o Short continuou tocando com `vigente=true`. Causa: as chaves de debug só são lidas quando o serviço conecta. Evitar: desligar e religar o serviço depois de criar ou apagar uma chave.
- 2026-12-13: o autofill do Google podia salvar a senha de controle. Causa: `contentType = NewPassword`; e o Compose abre a sessão ao focar qualquer campo, mesmo com a janela excluída. Evitar: `contentDataType = ContentDataType.None` no campo e `importantForAutofill` na decorView; conferir `sending fill request` no logcat.
- 2026-12-13: o Histórico continuava visível ao voltar ao app sem pedir a senha. Causa: a sessão expirava, mas a tela protegida já aberta não fechava. Evitar: ao sair do app (`ON_STOP`), fechar também a tela (RN-42, RN-46).
- 2026-12-13: a chave do administrador ficava ligada depois de desativar pela senha. Causa: `removeActiveAdmin` é assíncrono e `adminAtivo()` lido logo depois ainda diz true. Evitar: tratar como desligado até o Android confirmar (`removendoAdmin`).
- 2026-12-13: a senha foi removida sem ser digitada. Causa: `pedeSenha` respeitava a sessão de 5 min também para trocar ou remover a senha. Evitar: `Operacao.SENHA` sempre pede (RN-42), a tela da senha não pede de novo e fecha ao sair do app.
- 2026-12-13: confirmar a senha e apertar Home voltava na tela da senha. Causa: o PBKDF2 terminava depois do `ON_STOP` (o Compose parado não cancela a corrotina) e o pedido seguia. Evitar: `aoSairDoApp` fecha o pedido e limpa `pendente`; sem pedido, `concluirPedido` não libera nada.

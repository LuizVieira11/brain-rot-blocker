# Próximo passo: usuário testa as Etapas 2 a 6 no Motorola; só depois Etapa 7

Etapas 0 a 5 commitadas. Etapa 6 (RN-13, RN-16, RN-20 a RN-31) aprovada e commitada. Regressão da raiz nula coberta por `LimiteTest` (`baseDaAmostra`); a chamada no serviço não tem teste. Falta Motorola das Etapas 2 a 6. Fluxo autônomo (`decisoes.md`).

## Roteiro Motorola, Etapa 6 (usuário)
- Limite (`modo_limite`): Shorts livre, aviso aos 4 min, sai aos 5; vídeo longo toca. Bloquear a tela no meio não conta.
- Horários (`modo_horarios`, 22:00 às 02:00): virada das 22:00 com o app aberto.
- Pausa (`pausar_15`) e reiniciar: segue livre. Mudar hora e fuso à mão com `simular_senha`.
- Detecção: usar Instagram e YouTube normalmente após uma atualização deles; não pode aparecer "quebrada" (log de debug).

## Pendências da Etapa 6
- Sem tela ainda: aviso de "quebrada" é só log de debug; notificação, Início e o botão de `desbloquearQuebrado` são da Etapa 7. O Início deve ignorar marca de versão diferente da instalada.
- `direct_thread_header` não está em `IDS_CLASSIFICADOR`: só é consultado com a contagem armada (`paraSaude`).
- Mudança de hora ou fuso com o serviço desligado não é vista (RN-30).
- Tempo na tela inicial de até 5 s pode entrar na amostra (intervalo entre tiques).
- Serviço religado com o app parado na tela só age no próximo evento.

## Roteiro Motorola, Etapa 5 (usuário)
- Instalar o debug e ligar o serviço. Ligar as chaves (o serviço lê só ao conectar; depois de criar, desligar e ligar o serviço):
  `adb shell run-as com.luizvieira11.brainrotblocker touch files/ig_explorar` (só busca), `files/ig_explorar_tudo` (bloquear tudo, vence), `files/ig_para_voce`. Desligar: `rm -f` no mesmo arquivo.
- Explorar: tocar na lupa abre a busca; buscar um amigo e sair da busca leva ao feed; hashtag e áudio continuam liberados; Reel aberto pelos resultados toca e passar volta.
- Ficar 1 min parado na busca e voltar 2 vezes: chega ao feed. Sair pela aba Início e voltar à lupa: a busca abre de novo.
- Bloquear tudo: tocar na lupa volta ao feed.
- Para você, Instagram em inglês e em português: o feed vai para "Seguindo"; rolar não reabre o menu; voltar troca de novo.
- Sem chaves: Explorar e feed livres; aba Reels e Shorts seguem bloqueados.
- Anotar versão do Instagram e bateria.

## Roteiro Motorola, Etapa 4 (usuário)
- Reel recebido em conversa abre, e passar volta à conversa.
- Vídeo aberto pelo perfil de outra pessoa, pela busca por nome, pelo Explorar e pelo feed: toca e passar volta.
- Arrasto parcial no visualizador (esperado: volta).
- Reel terminando: anotar se avança sozinho.
- Stories, Direct, perfil e busca funcionam.
- Abrir pelo Explorar e deslizar logo em seguida, 10 vezes: o 2º vídeo nunca toca.
- Deslizar, esperar 10 s e abrir outro vídeo: toca.
- Deslizar, ir ao Início, voltar minutos depois e abrir pelo feed: toca.
- Deslizar até voltar, esperar 10 s e abrir outro vídeo: toca; deslizar nele: volta.
- Anotar a versão do Instagram.

## Pendências
- Motorola, Etapa 2: Short pela aba, feed, busca e link do WhatsApp; vídeo longo 30 s; rolar Início e busca; versão do YouTube; bateria; quanto o Short toca. RN-06: "início" só na 3ª classificação em até 1,5 s.
- Motorola, Etapa 3: instalar o debug e ligar o serviço; 1º, tocar em Reels e conferir que a barra de abas continua visível (sem ela a aba não é bloqueada); tocar em Reels volta com a mensagem; Reel no feed continua; Direct, perfil, stories e busca intactos; Shorts e TikTok seguem bloqueados; anotar a versão do Instagram.
- RN-07 no Android 9 a 13: AVD `Pixel_API33` criado; falta o usuário entrar na Play nele e instalar o TikTok Lite.
- Sem fixture: feed sem Reel no topo, story ativo (só destaque próprio), story de terceiro, conversa do Direct, visualizador aberto por Direct, perfil ou busca; perfil aberto pela grade, hashtag, áudio, menu do logo em português.
- RN-09, regra: a troca só é consumida por leitura começada depois dela; enquanto pendente, o serviço relê; vence em 5 s (`PRAZO_TROCA_MS`). `trocado` vence quando não há leitura válida há 5 s (`vencerTrocado`).
- RN-09, limite que sobra: deslizar, sair e abrir outro antes da próxima leitura bloqueia o 1º do novo. Janela: a leitura em andamento + 250 ms, até cerca de 3,3 s a frio; os 5 s só valem com raiz nula.

## Limites aceitos da Etapa 5 (não bloqueantes)
- "Só busca": se a grade continuar na tela, há um ciclo de tocar e voltar.
- Aparelho mais lento que 1,9 s: o toque é dado como falho.
- A desistência do "Para você" vale a visita (até 10 min sem leitura do Instagram).
- Voltar do Following em menos de 5 s e rolar deixa o "Para você" livre até a próxima leitura do feed.
- Se o Android aceitar o toque no logo e o menu não abrir, outro menu de 2 itens aberto em até 2,15 s recebe o toque.
- Releitura atrasada mais de 250 ms deixa aberto o menu sem a opção.

# Próximo passo: revisar a correção da RN-09, commit e Motorola; depois Etapa 5

Etapas 0 a 3 commitadas. Etapa 4 (RN-09) implementada em 2026-12-12, commitada. Falta Motorola das Etapas 2, 3 e 4. Fluxo autônomo (`decisoes.md`).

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
- Sem fixture: feed sem Reel no topo, story ativo (só destaque próprio), story de terceiro, conversa do Direct, visualizador aberto por Direct, perfil ou busca.
- RN-09, regra: a troca só é consumida por leitura começada depois dela; enquanto pendente, o serviço relê; vence em 5 s (`PRAZO_TROCA_MS`). `trocado` vence quando não há leitura válida há 5 s (`vencerTrocado`).
- RN-09, limite que sobra: deslizar, sair e abrir outro antes da próxima leitura bloqueia o 1º do novo. Janela: a leitura em andamento + 250 ms, até cerca de 3,3 s a frio; os 5 s só valem com raiz nula.
- RN-11 reescrita na spec em 2026-12-12; reconfirmar o menu do logo no build atual antes da Etapa 5 (`sonda-instagram.md`).

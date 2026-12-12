# Próximo passo: Etapa 4 (um vídeo por vez)

Etapas 0 a 2 commitadas. Etapa 3 implementada em 2026-12-12, aprovada pelo reviewer, sem commit, falta Motorola. Fluxo autônomo (`decisoes.md`).

## Para a Etapa 4
- Fixtures `visualizador-explorar` e `visualizador-feed` já existem; o visualizador não tem a barra de abas e hoje é DESCONHECIDA.
- O serviço busca por ID (`classificarPorIds`) e monta uma árvore podada: regra por estrutura ou rolagem exige rever. A parada antecipada exige que regra de bloqueio seja só positiva e venha antes das de tela segura.
- Eventos e IDs do pager: `sonda-instagram.md`. Fixture nova entra nas listas fixas dos testes.
- RN-11 não bate com o Instagram atual: resolver com o usuário antes da Etapa 5.

## Pendências
- Motorola (usuário), Etapa 2: Short pela aba, feed, busca e link do WhatsApp; vídeo longo 30 s; rolar Início e busca; versão do YouTube; bateria; quanto o Short toca. RN-06: "início" só na 3ª classificação em até 1,5 s.
- Motorola, Etapa 3: instalar o debug e ligar o serviço; 1º, tocar em Reels e conferir que a barra de abas continua visível (sem ela a aba não é bloqueada); tocar em Reels volta com a mensagem; Reel no feed continua; Direct, perfil, stories e busca intactos; vídeo do Explorar abre (deslizar ainda passa, é Etapa 4); Shorts e TikTok seguem bloqueados; anotar a versão do Instagram.
- RN-07 no Android 9 a 13: AVD `Pixel_API33` criado; falta o usuário entrar na Play nele e instalar o TikTok Lite.
- Sem fixture: feed sem Reel no topo, story ativo (só destaque próprio), story de terceiro, conversa do Direct, visualizador aberto por Direct, perfil ou busca.

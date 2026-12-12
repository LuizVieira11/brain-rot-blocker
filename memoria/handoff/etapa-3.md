# Próximo passo: Etapa 3 (aba Reels)

Etapas 0 a 2 commitadas. Fluxo autônomo vale para todas as etapas (`decisoes.md`): planner → executioner → reviewer, sem aprovar plano; commit só quando pedido.

Antes de planejar: o Instagram 458 no `emulator-5554` está sem login. O usuário precisa entrar (de preferência conta de teste); agente não digita credenciais.

- Captura de árvore e limpeza das fixtures: `convencoes.md` e `armadilhas.md`.
- O serviço busca só `IDS_CLASSIFICADOR` e classifica uma árvore podada (`arvorePodada`). Vale enquanto o classificador olhar só `viewId`; regra por texto ou estrutura exige rever isso.
- O teste da árvore podada tem as fixtures numa lista fixa: fixture nova precisa entrar nela.
- RN-11 não bate com o Instagram atual: resolver com o usuário antes da Etapa 5 (`sonda-instagram.md`).

## Pendências das etapas anteriores

- Etapa 2 no Motorola (usuário): Short pela aba, feed, busca e link do WhatsApp; vídeo longo 30 s sem sair nem travar; rolar Início e busca; versão do YouTube (fixtures são da 21.18.164); bateria; quanto o Short toca antes de sair. RN-06: "início" só na 3ª classificação em até 1,5 s, voltas mais espaçadas repetem o voltar.
- RN-07 no Android 9 a 13: emulador API 28 ou 33 com TikTok Lite.
- Reduções opcionais de atraso (reviewer, não feitas): parar a busca ao achar o ID do player; booleano `agendada` no lugar de `hasMessages`; avaliar `notificationTimeout=0`.

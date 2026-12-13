# Próximo passo: Etapa 7, quando o usuário pedir

Teste no Motorola (2026-12-13): o usuário fez as seções 1 a 4 do roteiro (Etapas 2 a 5) e informou que funcionam. **Falta a seção 5 (Etapa 6: limite, horários, pausa, quebrada, relógio)**, sem tempo de fazer; passou só no emulador.
Em aberto: o celular esquentou um pouco no teste (no cabo USB; causa não medida). APK debug com ~33 MB, quase todo dex; release está com `isMinifyEnabled = false` (tamanho com R8 não medido).

Etapas 0 a 6 commitadas. Fluxo autônomo (`decisoes.md`).

Roteiro do aparelho (preparação, chaves e passos): `testes/roteiro-motorola.md`. O usuário devolve o arquivo marcado e o log.

## Depende do usuário, fora do Motorola
- RN-07 no Android 9 a 13: AVD `Pixel_API33` criado; entrar na Play nele e instalar o TikTok.

## Limites conhecidos
- RN-09: passar, sair e abrir outro vídeo antes da próxima leitura bloqueia o 1º do novo (leitura em andamento + 250 ms, até ~3,3 s a frio; 5 s com raiz nula).
- RN-10/11: se a grade ficar na tela no "Só busca", há um ciclo de tocar e voltar; aparelho que demore mais de 1,9 s faz o toque contar como falho; a desistência do "Para você" vale a visita (10 min); voltar do Following em menos de 5 s e rolar deixa o "Para você" livre; se o toque no logo não abrir o menu, outro menu de 2 itens em até 2,15 s recebe o toque; leitura atrasada mais de 250 ms deixa aberto um menu sem a opção.
- RN-13: YouTube em tela cheia não é reconhecido. Sem tela ainda, "quebrada" é só log; notificação, Início e `desbloquearQuebrado` são da Etapa 7, que deve ignorar marca de versão diferente da instalada.
- RN-30: mudança de hora com o serviço desligado não é vista. Até 5 s de tela inicial podem entrar no consumo.
- Bateria: leitura a cada 5 s em app-alvo, em todos os modos. Se pesar no Motorola, o primeiro ajuste é não ler no modo SEMPRE sem pausa ativa.

## Sem fixture
Feed sem Reel no topo, story ativo e de terceiro, visualizador aberto por Direct, perfil ou busca, perfil pela grade, hashtag, áudio, menu do logo em português.

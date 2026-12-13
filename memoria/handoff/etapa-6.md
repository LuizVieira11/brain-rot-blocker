# Próximo passo: usuário testa as Etapas 2 a 6 no Motorola; só depois Etapa 7

Etapas 0 a 6 commitadas. Fluxo autônomo (`decisoes.md`).

## Preparação (uma vez)
- PC com o celular ligado por USB, depuração USB ativa. `adb` em `%LOCALAPPDATA%\Android\Sdk\platform-tools`.
- Instalar: `adb install -r androidApp\build\outputs\apk\debug\androidApp-debug.apk` (gerado do commit `f8c07d5` em diante). Ligar o serviço de Acessibilidade.
- Ver o que o app fez: `adb logcat -s BrainRotBlocker`.
- Criar chave: `adb shell run-as com.luizvieira11.brainrotblocker touch files/<chave>`. Apagar: o mesmo com `rm -f`.
- O serviço só lê as chaves ao conectar: **desligar e ligar o serviço depois de cada mudança**.
- **Entre uma etapa e outra:** apagar todas as chaves e desligar e ligar o serviço.
- Anotar as versões do Instagram e do YouTube, e a bateria.

## 1. Etapa 2, Shorts (sem chave)
- Short pela aba, feed, busca e link do WhatsApp: sai. Anotar quanto toca antes.
- Vídeo longo toca 30 s sem sair nem travar; rolar Início e busca.

## 2. Etapa 3, aba Reels (sem chave)
- Primeiro: tocar em Reels e conferir que a barra de abas continua visível (sem ela a aba não é bloqueada). A aba sai com a mensagem.
- Reel no feed continua; Direct, perfil, stories e busca intactos; TikTok volta à tela inicial.

## 3. Etapa 4, um vídeo por vez (sem chave)
- Reel recebido em conversa, do perfil de outra pessoa, da busca por nome, do Explorar e do feed: toca; passar volta à origem.
- Arrastar um pouco e soltar: volta. Deixar um Reel terminar: anotar se avança sozinho.
- Abrir pelo Explorar e passar logo, 10 vezes (uma com o Instagram recém-aberto): o 2º vídeo nunca toca.
- Passar, esperar 10 s, abrir outro: toca; passar nele: volta.
- Passar, ir à tela inicial, voltar minutos depois e abrir pelo feed: toca.

## 4. Etapa 5, Explorar e "Para você"
Testar o Explorar **sem** `ig_para_voce` (senão o feed vai para "Seguindo", que não tem a barra de abas).
- Chave `ig_explorar`: tocar na lupa abre a busca (conferir também com o Instagram recém-aberto). Buscar um amigo e sair: feed. Hashtag e áudio liberados; Reel dos resultados toca e passar volta.
- Parado 1 min na busca e voltar 2 vezes: feed. Sair pela aba Início e voltar à lupa: a busca abre.
- Trocar por `ig_explorar_tudo`: tocar na lupa volta ao feed.
- Só `ig_para_voce`, em inglês e em português: o feed vai para "Seguindo"; rolar não reabre o menu; voltar troca de novo.
- Sem chaves: Explorar e feed livres.

## 5. Etapa 6, tempo
- `modo_limite` (5 min): Shorts livre, aviso aos 4 min, sai aos 5; vídeo longo toca; tela bloqueada não conta.
- `modo_horarios` (22:00 às 02:00): virada das 22:00 com o app aberto. Fora da faixa fica livre.
- `pausar_15` e reiniciar o celular: segue livre.
- `simular_quebra`, sozinha: **desliga todo o bloqueio**; Instagram em 2 sessões somando 3 min gera "quebrada" no log. Apagar depois.
- Uso normal após uma atualização do Instagram ou YouTube: não pode aparecer "quebrada".
- **Por último**, `simular_senha` + `modo_horarios` e mudar hora ou fuso à mão: passa a valer fora da faixa. Marca "suspeito" por 24 h de uso, e nesse período o limite diário não zera. Ao terminar: hora e fuso automáticos de volta; apagar o estado com o serviço desligado: `adb shell run-as com.luizvieira11.brainrotblocker rm -f shared_prefs/tempo.xml`.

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

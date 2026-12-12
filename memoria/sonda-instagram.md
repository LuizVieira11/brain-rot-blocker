# Sonda do Instagram (2026-12-10)

Motorola Edge 60 Pro, Android 17 (API 37), Instagram 458.0.0.48.163 em inglês, YouTube 21.47.483. IDs mudam a cada versão. Prefixo `com.instagram.android:id/`.

## Um vídeo por vez (RN-09): viável
Sinal: `TYPE_VIEW_SCROLLED` de `androidx.viewpager.widget.ViewPager`.
- Abrir um vídeo: 1 evento com `ScrollDeltaY=0`, `FromIndex=0`, `ItemCount=-1`. Não é passar.
- Passar o dedo: vários eventos com `ScrollDeltaY>0`; `FromIndex` vai de 0 a 1.
- Igual na aba Reels e no visualizador aberto pelo Explorar.
- As abas do app também são um pager (`swipeable_tab_view_pager`, horizontal): filtrar por rolagem vertical.
- Ainda não testado: vídeo aberto pelo Direct, pelo perfil de outra pessoa e pela busca por nome (o resto está na sonda da RN-09, abaixo).

## Telas
| Tela | IDs que identificam |
|---|---|
| Aba Reels | `clips_tab` selecionada, componentes `clips_*` |
| Visualizador (vindo do Explorar) | `clips_viewer_view_pager`, `clips_viewer_action_bar` |
| Grade do Explorar | `explore_action_bar`, `grid_card_layout_container`, `search_tab` selecionada |
| Campo de busca na grade | `action_bar_search_edit_text` (classe Button, clicável) |
| Busca | `action_bar_search_edit_text` (classe EditText), `action_bar_button_back` |
| Feed inicial | `feed_tab` selecionada, `main_feed_action_bar`, `title_logo` |

- Um "voltar" a partir da busca (e outro, se o teclado estiver aberto) retorna à grade.
- **RN-11 não bate com o app:** não há aba "Para você"/"Seguindo". Tocar no logo abre um menu com "Following" e "Favorites" (`context_menu_item_label`). A RN-11 foi reescrita em 2026-12-12 por causa disso.

## Build 458.0.0.58.163, emulador API 37 (2026-12-12, Etapa 3)
Fixtures em `shared/src/androidHostTest/resources/fixtures/instagram/458.0.0.58.163/`.

- Barra de abas (`tab_bar`): `feed_tab`, `clips_tab`, `direct_tab`, `search_tab`, `profile_tab`. A aba atual tem `selected="true"` no próprio nó.
- Aba Reels: nenhum ID exclusivo (o visualizador tem os mesmos `clips_*`). Sinal usado: `clips_tab` selecionado (RN-08).
- Visualizador (feed ou Explorar), campo de busca e destaque próprio: sem barra de abas. Destaque: `reel_viewer_root` (`reel_*` aqui é stories).
- Um toque simples no Reel do feed pode abrir o visualizador; no fim do Reel aparecem "Watch more reels" e "Watch again".
- Tempo do toque na aba Reels até `acao=Voltar`, 10 amostras: `notificationTimeout=250` mediana 510 ms (437 sem as 3 primeiras); `0` mediana 402 ms (404). Não adotado.

## Sonda da RN-09 (2026-12-12, .58, emulador): GO
Sequências reais em `fixtures/instagram/458.0.0.58.163/eventos/` (`classe fonte dy dx de ate n`).
- Passar: 100% das passagens (Explorar 10/10, feed 10/10) com ao menos 1 `ViewPager` de `dy != 0`; a fonte é `clips_viewer_view_pager`. Com o agrupamento de eventos pode chegar um só, de `dy` pequeno.
- Arrasto parcial: `dy=-30` na gravação da fixture (e `-7` na sonda); o valor varia.
- Abrir pelo feed ou pelo Explorar: 1 evento com `dy=0` (`abertura.txt` tem 2 linhas, uma de cada, regravadas em 2026-12-12; na primeira rodada o Explorar não emitiu nenhum, então pode vir ou não).
- Sem falso positivo: abrir (`dy=0`), comentários (`IgLazyColumn`), compartilhar, abas do perfil (`profile_viewpager`, `dy=0`), rolar o feed.
- Voltar no 11º vídeo cai direto na origem (não no vídeo anterior). Arrasto parcial gera evento vertical. Puxar para baixo no 1º não gera evento. O vídeo repete, não avança sozinho.
- Pela grade do próprio perfil o visualizador teve um item só: nada a passar.
- Serviço pronto: 10 passagens no Explorar, 1 voltar cada, nenhum duplo; consulta de IDs com mediana 46 ms (p90 149, 534 leituras).
- Depois de reabrir o app a barra de abas virou flutuante; os IDs não mudaram.

## Build .58 (2026-12-12)
- Tocar no logo do feed troca o título para "Home" e abre um menu que não terminou de desenhar na captura; "Following"/"Favorites" só foram vistos no .48. Reconfirmar antes da Etapa 5.

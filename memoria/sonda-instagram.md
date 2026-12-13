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

## Sonda da Etapa 5 (2026-12-12, .58, emulador API 37, inglês)
Árvores limpas no repo: `fixtures/instagram/458.0.0.58.163/` (`explorar-rolado`, `perfil-busca`, `feed-menu`, `feed-seguindo`).

- Grade no topo: `explore_action_bar`, `action_bar_search_edit_text` (Button, clicável), `grid_card_layout_container`, `search_tab` selecionado.
- **Grade rolada (2 deslizes): `explore_action_bar` e o campo SOMEM da árvore**; ficam `grid_card_layout_container` + `search_tab` selecionado. Voltam com uma rolagem curta para cima. A grade pareceu guardar a posição ao sair e reentrar (indício).
- Busca: sem `tab_bar` e sem `explore_action_bar`; `action_bar_search_edit_text` (EditText), `action_bar_button_back`. 1º voltar fecha o teclado, 2º volta à grade com os mesmos IDs.
- Perfil aberto pela busca: **sem `tab_bar`** (logo sem `search_tab`) e sem `explore_action_bar`; `profile_action_bar`, `profile_tab_layout`, `media_set_row_content_identifier`; sem `grid_card_layout_container`.
- Voltar na grade (no topo da posição ou rolada, sem a barra) vai direto ao feed.
- Menu do logo: aparece em até 3 s e é **outra janela**: `rootInActiveWindow` passa a ser só o popup (13 nós), sem `title_logo`. IDs `context_menu` > `context_menu_options_list` > 2x `context_menu_item` (Button, clicável) > `context_menu_start_items` > `context_menu_item_label` (não clicável; o pai também não). Ordem: "Following", "Favorites". Só o texto distingue os itens (rótulo com `text` e `content-desc`); os IDs são genéricos de menu.
- Alvo do logo: `title_logo` não é clicável; o ancestral clicável é `action_bar_title_view`. `ACTION_CLICK` não foi testado (toques por `adb input`).
- Feed Following: **sem `title_logo`, `main_feed_action_bar` e `tab_bar`**; tem `action_bar_title`, `action_bar_button_back`. Voltar: o logo reaparece.
- Para você rolado um deslize: `title_logo` e `main_feed_action_bar` somem; `feed_tab` continua selecionado.
- Não visto: perfil aberto pela grade, páginas de hashtag e áudio, menu em português.
- Implementação (2026-12-12): `ACTION_CLICK` funcionou no campo de busca, no logo (ancestral) e no item do menu; gestos não foram necessários. Do toque à tela nova na árvore: campo 516 a 940 ms, logo ao menu 270 a 591 ms, item ao Following 535 a 663 ms (p90 cerca de 940 ms), daí `ESPERA_CLIQUE_MS = 1900`. Buscas recentes abertas (resultados sem barra de abas) não são reconhecidas como grade.

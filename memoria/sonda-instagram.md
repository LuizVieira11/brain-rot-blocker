# Sonda do Instagram (2026-12-10)

Motorola Edge 60 Pro, Android 17 (API 37), Instagram 458.0.0.48.163 em inglês, YouTube 21.47.483. IDs mudam a cada versão. Prefixo `com.instagram.android:id/`.

## Um vídeo por vez (RN-09): viável
Sinal: `TYPE_VIEW_SCROLLED` de `androidx.viewpager.widget.ViewPager`.
- Abrir um vídeo: 1 evento com `ScrollDeltaY=0`, `FromIndex=0`, `ItemCount=-1`. Não é passar.
- Passar o dedo: vários eventos com `ScrollDeltaY>0`; `FromIndex` vai de 0 a 1.
- Igual na aba Reels e no visualizador aberto pelo Explorar.
- As abas do app também são um pager (`swipeable_tab_view_pager`, horizontal): filtrar por rolagem vertical.
- Não testado: vídeo aberto pelo Direct, perfil e feed; ID da fonte do evento dentro do serviço (Etapa 4).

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
- **RN-11 não bate com o app:** não há aba "Para você"/"Seguindo". Tocar no logo abre um menu com "Following" e "Favorites" (`context_menu_item_label`). A RN-11 atual daria "voltar" no feed inicial. Resolver antes da Etapa 5 (muda a spec).

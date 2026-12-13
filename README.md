# BrainRotBlocker

Bloqueie o vídeo curto de rolagem infinita sem abrir mão do resto do app.

![Android 9+](https://img.shields.io/badge/Android-9%2B-3DDC84?logo=android&logoColor=white)
![Kotlin Multiplatform](https://img.shields.io/badge/Kotlin-Multiplatform-7F52FF?logo=kotlin&logoColor=white)
![Compose Multiplatform](https://img.shields.io/badge/UI-Compose%20Multiplatform-4285F4?logo=jetpackcompose&logoColor=white)
![Status](https://img.shields.io/badge/status-em%20desenvolvimento-orange)

Você abre o app, marca o que quer bloquear, escolhe quando, e pronto. Quando uma tela bloqueada aparece, o app volta (ou vai para a tela inicial) e mostra uma mensagem curta.

## O que dá para bloquear

| App | Opções |
|---|---|
| YouTube | Só os Shorts, ou o app inteiro |
| Instagram | Reels, Explorar ("Só busca" ou "Bloquear tudo"), feed "Para você", ou o app inteiro |
| TikTok e TikTok Lite | O app inteiro |

No Instagram, um vídeo que alguém mandou no Direct (ou que você abriu do feed, do perfil ou da busca) toca normalmente. O que o app impede é passar para o próximo.

## Quando bloquear

- Sempre ligado, por horários ou depois de um limite diário
- Pausa temporária, com número limitado de usos
- Aviso quando uma atualização do YouTube ou do Instagram pode ter quebrado a detecção

## Privacidade

- O app **não pede permissão de internet**: nada do que você vê ou faz sai do aparelho.
- Ele usa o serviço de Acessibilidade do Android para reconhecer qual tela está aberta, e só para isso.

## Andamento

- [x] Bloqueio de TikTok, YouTube e Instagram
- [x] Horários, limite diário e pausa
- [x] Telas, ajustes, tema claro e escuro, português e inglês
- [ ] Teste completo em aparelho físico das telas e dos horários
- [ ] Senha de controle (definida por um conhecido) e histórico
- [ ] Bloqueio de sites adultos e maliciosos (DNS Privado ou VPN local de DNS)

## Limitações

- O reconhecimento depende das telas do YouTube e do Instagram. Uma atualização deles pode exigir uma atualização daqui.
- Miniaturas de Shorts no feed continuam aparecendo; o que é bloqueado é o player.
- Navegadores e clientes alternativos do YouTube não são cobertos.
- O app não impede que você o desligue ou desinstale.

## Como compilar

Precisa do Android Studio (ou do Android SDK) e de um aparelho ou emulador com Android 9 ou mais novo. No Windows, use `.\gradlew.bat`.

```bash
./gradlew :androidApp:assembleDebug        # gera o APK
./gradlew :shared:testAndroidHostTest      # roda os testes
adb install -r androidApp/build/outputs/apk/debug/androidApp-debug.apk
```

Na primeira abertura o app pede a ativação do serviço de Acessibilidade. Nada é bloqueado antes de você concluir esse primeiro uso. Se o Android recusar a ativação de um APK instalado por fora da loja, libere "Permitir configurações restritas" na tela de informações do app.

## Estrutura

| Pasta | Conteúdo |
|---|---|
| `androidApp/` | Serviço de Acessibilidade e tudo que depende do sistema |
| `shared/` | Regras de bloqueio, detecção de telas e interface em Compose |
| `spec/` | [Especificação do produto](spec/ESPECIFICACAO.md) |
| `DESIGN.md` | [Sistema visual](DESIGN.md) |
| `testes/` | [Roteiro de teste no aparelho](testes/roteiro-motorola.md) |

A fonte Figtree é usada sob a [SIL Open Font License](licencas/figtree-OFL.txt).

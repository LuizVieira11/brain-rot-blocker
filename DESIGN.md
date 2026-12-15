# DESIGN.md — BrainRotBlocker

> **Status: APROVADO pelo usuário em 2026-12-09. Congelado** (ver `CLAUDE.md`).
> Base técnica: Compose Multiplatform 1.13.0 + `compose-material3` 1.13.0 (de `gradle/libs.versions.toml`). Regras de produto ficam em `spec/ESPECIFICACAO.md`; aqui só o sistema visual e as telas.

---

## 1. Princípios

1. **Calmo, não punitivo.** O app ajuda alguém a se controlar. Tom de ferramenta, não de sermão. Nada de "Você está viciado". Bloqueio é fato: "Shorts está bloqueado até 22:00".
2. **Uma decisão por tela.** Cada tela tem uma pergunta no título ("O que bloquear?", "Quando bloquear?") e uma ação principal no rodapé. Há um bloqueio só.
3. **O estado sempre visível.** A pessoa sabe em um olhar se está protegida, o que falta (permissão desligada) e até quando.
4. **O azul tem significado.** O gradiente aparece só onde há proteção ativa ou a ação principal. Se está em todo lugar, deixa de dizer algo.
5. **Texto antes de enfeite.** Rótulos claros e listas bem alinhadas. Ícone serve para reconhecer algo, não para decorar.
6. **Honesto sobre limites.** Toda limitação técnica (DNS x VPN, desinstalação) é dita na tela, em linguagem simples.

### O que evitar (clichês de interface gerada por IA)

- Gradiente roxo-azul-rosa, "aurora", malha de cor ou brilho neon. Nosso gradiente é só azul e discreto.
- Glassmorphism (vidro fosco, blur por trás de cartões).
- Cartões com sombra grande e borda colorida em tudo; cartão dentro de cartão.
- Ícone dentro de círculo colorido em cada item de lista.
- Ilustrações 3D genéricas, mascotes, robôs, cérebros derretendo, "sparkles".
- Emojis em qualquer lugar (UI, strings, notificações). Proibido.
- Títulos de marketing ("Retome o controle da sua vida") e textos com três adjetivos.
- Texto em gradiente; ícones em gradiente.
- Tudo centralizado; botões em pílula enormes com sombra colorida.
- Contadores animados, confete, "streaks" com fogo.
- Paleta Tailwind padrão sem ajuste (`#3B82F6`, `#6366F1`) e fonte Inter por reflexo.
- Skeleton shimmer em telas que carregam em menos de 300 ms.

---

## 2. Cores

### 2.1 Tokens mapeados ao `ColorScheme` (Material 3)

Paleta própria, ajustada à mão (não gerada por cor dinâmica). **Cor dinâmica (Material You) desligada**, para o azul da marca ser sempre o mesmo.

| Papel M3 | Claro | Escuro |
|---|---|---|
| primary | `#1F4FD1` | `#A9BDFF` |
| onPrimary | `#FFFFFF` | `#0A2378` |
| primaryContainer | `#DCE4FF` | `#1C3BAE` |
| onPrimaryContainer | `#0A1D5C` | `#DCE4FF` |
| inversePrimary | `#B4C5FF` | `#1F4FD1` |
| secondary | `#4B5675` | `#C1C7DD` |
| onSecondary | `#FFFFFF` | `#2B3144` |
| secondaryContainer | `#DFE3F2` | `#41485D` |
| onSecondaryContainer | `#1A2238` | `#DFE3F2` |
| tertiary | `#006A66` | `#7DD8D0` |
| onTertiary | `#FFFFFF` | `#003734` |
| tertiaryContainer | `#B8EEE8` | `#00504D` |
| onTertiaryContainer | `#00201F` | `#A6F2EA` |
| error | `#B3261E` | `#FFB4AB` |
| onError | `#FFFFFF` | `#690005` |
| errorContainer | `#F9DEDC` | `#93000A` |
| onErrorContainer | `#410E0B` | `#FFDAD6` |
| background / surface | `#F2F4F9` | `#0E1017` |
| onBackground / onSurface | `#12141C` | `#E3E5EE` |
| surfaceVariant | `#D6DBE8` | `#2E3342` |
| onSurfaceVariant | `#444A5C` | `#C2C7D6` |
| surfaceContainerLowest | `#FFFFFF` | `#090B11` |
| surfaceContainerLow | `#E4E8F2` | `#161922` |
| surfaceContainer | `#DCE0EC` | `#1A1D27` |
| surfaceContainerHigh | `#D4D9E6` | `#242833` |
| surfaceContainerHighest | `#CBD1E0` | `#2F3340` |
| surfaceDim | `#C2C8D8` | `#0E1017` |
| surfaceBright | `#F2F4F9` | `#343845` |
| surfaceTint | = primary | = primary |
| outline | `#676E82` | `#8C92A4` |
| outlineVariant | `#B5BCCE` | `#444A5A` |
| inverseSurface | `#2A2E3A` | `#E3E5EE` |
| inverseOnSurface | `#EEF0F7` | `#2A2E3A` |
| scrim | `#000000` | `#000000` |

Uso dos papéis:
- **primary**: ação principal, switch ligado, seleção, foco.
- **secondary** (azul-ardósia): chips e segmentos não principais. Não compete com o primary.
- **tertiary** (verde-azulado): só para "pausa ativa" (estado temporário, diferente de "protegido").
- Fundo de tela = `surface`. Cartões de grupo = `surfaceContainerLow` (claro) / `surfaceContainer` (escuro). Rodapé de ação = `surfaceContainerHigh`.

### 2.2 Gradiente principal (azul)

| | Parada 0 (0%) | Parada 1 (55%) | Parada 2 (100%) |
|---|---|---|---|
| Claro | `#0F2E9E` | `#1F4FD1` | `#3366E8` |
| Escuro | `#0B1F6E` | `#1A3FB8` | `#2C5BDB` |

- **Ângulo: 135°** (canto superior esquerdo → inferior direito). Em Compose: `Brush.linearGradient(colorStops, start = Offset.Zero, end = Offset(w, h))` usando o tamanho real do elemento (com `Offset.Infinite` o ângulo só é 135° em área quadrada).
- **Texto e ícone sobre o gradiente: só `#FFFFFF` opaco**, nos dois modos. Branco com transparência reprova (ver 2.4).

**Pode aparecer em:**
- Cartão de estado da Início quando a proteção está **ativa** (um por tela).
- Botão principal do rodapé de ação (avançar, salvar, confirmar senha).
- Faixa superior da primeira tela do onboarding.

**Não pode aparecer em:**
- Texto, ícone, borda, divisor, switch, barra de progresso.
- Fundo de tela inteira, fundo de listas e mensagem de bloqueio.
- Estados de erro, aviso, proteção desligada ou pausa (esses usam containers semânticos).
- Mais de um elemento com gradiente na mesma tela visível.
- Botão desabilitado (vira `onSurface` 12% como no M3).

### 2.3 Cores semânticas (fora do `ColorScheme`, em `CompositionLocal` próprio)

| Token | Claro | Escuro | Uso |
|---|---|---|---|
| success | `#1B6E3A` | `#8BD9A2` | "Ativo", permissão concedida |
| successContainer / onSuccessContainer | `#D3F2DC` / `#06311A` | `#0F3D22` / `#B9F0C9` | Linha de permissão OK |
| warning | `#8A5300` | `#FFC27A` | Permissão desligada, otimização de bateria |
| warningContainer / onWarningContainer | `#FFE2BF` / `#2E1A00` | `#4A2D00` / `#FFDDB5` | Aviso de permissão |
| danger | = error | = error | Falha, senha errada, remover bloqueio |
| info | = primary | = primary | Dica neutra |
| paused | = tertiary | = tertiary | Pausa temporária ativa |

Cor nunca é o único sinal: todo estado semântico vem com ícone e texto.

### 2.4 Contraste WCAG (calculado)

Script: `C:\Users\LUIZGU~1\AppData\Local\Temp\claude\s\424554324245\scratchpad\contraste.py` (temporário, fora do projeto) (fórmula de luminância relativa WCAG 2.x, com autoteste preto/branco = 21:1). Mínimos: texto 4,5:1 (AA); componentes e bordas 3:1 (AA 1.4.11).

| Par (texto / fundo) | Claro | Escuro | Mín. |
|---|---|---|---|
| onPrimary / primary | 6,78 | 7,48 | 4,5 |
| onPrimaryContainer / primaryContainer | 12,35 | 7,25 | 4,5 |
| onSecondary / secondary | 7,27 | 7,68 | 4,5 |
| onSecondaryContainer / secondaryContainer | 12,34 | 7,10 | 4,5 |
| onTertiary / tertiary | 6,45 | 7,90 | 4,5 |
| onTertiaryContainer / tertiaryContainer | 13,40 | 7,32 | 4,5 |
| onError / error | 6,54 | 7,72 | 4,5 |
| onErrorContainer / errorContainer | 12,77 | 7,24 | 4,5 |
| onSurface / surface | 16,70 | 15,12 | 4,5 |
| onSurface / surfaceContainerHighest | 12,02 | 10,01 | 4,5 |
| onSurfaceVariant / surface | 8,02 | 11,25 | 4,5 |
| onSurfaceVariant / surfaceContainer | 6,69 | 9,96 | 4,5 |
| onSurfaceVariant / surfaceContainerHighest | 5,77 | 7,45 | 4,5 |
| primary (texto/link) / surface | 6,16 | 10,32 | 4,5 |
| primary / surfaceContainerHigh | 4,80 | 8,00 | 4,5 |
| error / surface | 5,94 | 11,19 | 4,5 |
| error / surfaceContainer | 4,95 | 9,90 | 4,5 |
| inverseOnSurface / inverseSurface (snackbar) | 11,90 | 10,78 | 4,5 |
| inversePrimary / inverseSurface (ação do snackbar) | 7,98 | 5,39 | 4,5 |
| success / surface | 5,72 | 11,35 | 4,5 |
| success / surfaceContainer | 4,77 | 10,04 | 4,5 |
| onSuccessContainer / successContainer | 11,97 | 9,57 | 4,5 |
| warning / surface | 5,75 | 11,99 | 4,5 |
| warning / surfaceContainer | 4,80 | 10,61 | 4,5 |
| onWarningContainer / warningContainer | 13,36 | 9,76 | 4,5 |
| outline (borda de campo) / surface | 4,62 | 6,12 | 3 |
| outline / surfaceContainer | 3,85 | 5,41 | 3 |
| primary (switch ligado) / surfaceContainerHighest | 4,43 | 6,84 | 3 |
| **branco / gradiente parada 0** | 11,02 | 14,63 | 4,5 |
| **branco / gradiente parada 1** | 6,78 | 8,58 | 4,5 |
| **branco / gradiente parada 2** | 4,99 | 5,79 | 4,5 |

A paleta proposta passou AA em todos os pares já na primeira execução; nada precisou ser corrigido. **Variações testadas e descartadas** (servem de limite para quem for ajustar a paleta depois):

| Variação testada | Contraste | Por que a proposta não usa |
|---|---|---|
| Gradiente parada 2 claro mais vivo `#4C8DF6` com branco | 3,26 | reprova; usar `#3366E8` (4,99) |
| Gradiente parada 2 escuro `#3D7BEF` com branco | 3,98 | reprova; usar `#2C5BDB` (5,79) |
| Texto branco 72% sobre parada 2 clara | 3,37 | reprova; só branco opaco no gradiente (90% ainda dá 4,38) |
| outline claro `#8A90A2` sobre surfaceContainer | 2,74 | reprova; usar `#737A8E` (3,69) |
| success claro `#2E8B4F` sobre surfaceContainer | 3,68 | reprova; usar `#1B6E3A` (5,42) |
| warning claro `#B26B00` sobre surface | 3,96 | reprova; usar `#8A5300` (5,96) |
| onSurfaceVariant escuro `#9AA0B2` sobre Highest | 4,82 | passa raspando; `#C2C7D6` (7,45) dá margem |

`outlineVariant` é só divisor decorativo e não precisa de 3:1; nunca é a única borda de um controle.

---

## 3. Tipografia, espaçamento, raios, elevação, movimento

### 3.1 Fonte

**Figtree** (Google Fonts, licença SIL Open Font License 1.1; confirmar o `OFL.txt` que vem no download).
- Por quê: geométrica com caráter próprio, legível em tamanhos pequenos, acentos do pt-BR bem desenhados, e não é a Inter que todo app gerado usa.
- Arquivos estáticos em `composeResources/font/`: `figtree_regular.ttf` (400), `figtree_medium.ttf` (500), `figtree_semibold.ttf` (600), `figtree_bold.ttf` (700). Cerca de 4 × 60 KB. Sem dependência nova (`Font(Res.font.x)` já vem de `compose-components-resources`).
- Algarismos tabulares (`fontFeatureSettings = "tnum"`) em contagens regressivas e horários.

### 3.2 Escala (`Typography` do M3, valores em sp)

| Papel | Tamanho / linha | Peso | Uso |
|---|---|---|---|
| displaySmall | 36 / 44 | 700 | Contagem regressiva (pausa, senha esquecida) e limite diário |
| headlineMedium | 28 / 36 | 700 | Pergunta da tela ("O que bloquear?") |
| headlineSmall | 24 / 32 | 600 | Estado no cartão da Início |
| titleLarge | 22 / 28 | 600 | Barra superior |
| titleMedium | 17 / 24 | 600 | Nome do app no cartão |
| titleSmall | 14 / 20 | 600 | Cabeçalho de seção |
| bodyLarge | 16 / 24 | 400 | Item de lista, texto principal |
| bodyMedium | 14 / 20 | 400 | Descrições, "Continua liberado: ..." |
| labelLarge | 14 / 20 | 600 | Botões, segmentos |
| labelMedium | 12 / 16 | 500 | Rótulos de dia, contadores |

Letter-spacing 0 (Figtree já é aberta); headline com −0,25 sp. Nunca texto em caixa alta inteira.

### 3.3 Espaçamento (grade de 4 dp)

`xs 4` · `s 8` · `m 12` · `l 16` · `xl 24` · `xxl 32` · `xxxl 48`
- Margem lateral da tela: 20 dp. Entre seções: 24 dp. Dentro de cartão: 16 dp horizontal.
- Item de lista: altura mínima 56 dp (uma linha) / 72 dp (duas linhas).

### 3.4 Raios (`Shapes`)

| Token | Raio | Uso |
|---|---|---|
| extraSmall | 6 dp | Chip de dia da semana (quadrado arredondado) |
| small | 10 dp | Campo de texto, segmento |
| medium | 16 dp | Cartão de grupo, aviso |
| large | 24 dp | Cartão de estado da Início, folha inferior |
| extraLarge | 28 dp | Rodapé de ação flutuante |
| full | 50% | Switch, botão principal do rodapé |

Cartões de grupo com 16 dp, não 28: evita a "pílula gigante" do template.

### 3.5 Elevação

Plano, por cor de superfície (tonal), não por sombra.
- Nível 0: tela. Nível 1: cartões (`surfaceContainerLow`). Nível 2: rodapé de ação (`surfaceContainerHigh` + sombra 2 dp só quando há conteúdo rolando por baixo). Nível 3: diálogos e folhas.
- Sem sombra colorida. Sem borda em cartão (a diferença de tom basta); borda `outlineVariant` 1 dp só no modo escuro se o teste em aparelho mostrar pouca separação.

### 3.6 Movimento

| Token | Duração | Curva | Uso |
|---|---|---|---|
| short | 150 ms | `EmphasizedDecelerate` | Switch, segmento, check |
| medium | 250 ms | `Emphasized` | Expandir cartão, troca de estado na Início |
| long | 350 ms | `Emphasized` | Transição entre passos 1 e 2 (deslize horizontal 24 dp + fade) |

- Barra de passos anima a largura do segmento preenchido.
- Mensagem de bloqueio entra e sai com fade de 200 ms, sem zoom.
- Nada em loop infinito, exceto o indicador de progresso.
- **Redução de movimento**: se `Settings.Global.ANIMATOR_DURATION_SCALE == 0` (ou "Remover animações" ligado), troca deslizes por troca direta e mantém só fades de até 100 ms.

---

## 4. Componentes

### 4.1 Ícones (Material Symbols)

- Estilo **Rounded**, peso 400, grade 0, tamanho óptico 24, **FILL 0** no padrão e **FILL 1** no estado selecionado/ativo (arquivo separado, sufixo `_fill`).
- Origem: fonts.google.com/icons → ícone → aba Android → baixar XML (licença Apache 2.0). Salvar em `shared/src/commonMain/composeResources/drawable/` como `ic_<nome>.xml` / `ic_<nome>_fill.xml`. Carregar com `painterResource(Res.drawable.ic_shield)`; cor via `Icon(tint = ...)`.
- **Atenção ao baixar**: o XML do Android costuma vir com `android:tint="?attr/colorControlNormal"`. Referência a recurso Android não funciona em `composeResources`: remover esse atributo de cada arquivo.
- Não usar `material-icons-extended` (antigo, pesado e não é Material Symbols).
- Tamanhos: 24 dp padrão, 20 dp dentro de botão, 16 dp no polegar do switch.
- Todo ícone com significado tem `contentDescription` traduzida; ícone ao lado de texto que já diz o mesmo usa `null`.
- Os nomes abaixo precisam ser conferidos no catálogo ao baixar (pesquisa não verificou um a um).

### 4.2 Marcas de terceiros (YouTube, Instagram, TikTok)

A referência mostra os logos oficiais. **Não usar logos de terceiros na primeira versão.** Os donos das marcas exigem autorização para usar logos (YouTube diz isso nas diretrizes de marca), e a Play pode tratar o uso como imitação de marca. Usar o nome do app em texto + ícone genérico (`smart_display` para YouTube, `photo_camera` para Instagram, `music_note` para TikTok) dentro de um quadrado `surfaceContainerHighest` de 40 dp com raio 10.

### 4.3 Cartão de app com chaves

```
[ícone 40dp]  YouTube                                   titleMedium
┌───────────────────────────────────────────────────────────┐ surfaceContainerLow, raio 16
│ Shorts                                (i)   [=====(o)]    │ 56dp
│─────────────────────────────────────────────────────────  │ divisor outlineVariant, recuo 16
│ O app inteiro                               [(o)=====]    │
└───────────────────────────────────────────────────────────┘
Continua liberado: busca, inscrições, vídeos e música.       bodyMedium, onSurfaceVariant
```
- Linha inteira clicável (alvo 56 dp), `Modifier.toggleable` com `Role.Switch`; TalkBack lê "Shorts, bloqueio, ligado, chave".
- Switch M3: ligado = trilho `primary`, polegar `onPrimary` com `ic_shield_fill` 16 dp em `primary`; desligado = padrão M3, sem ícone.
- Botão `(i)` = ícone `play_circle` (48 dp de alvo): abre folha "Como fica" com uma frase e imagem estática do que é escondido. Opcional por item.
- "O app inteiro" ligado: as outras chaves do cartão ficam ligadas e desabilitadas (38% de opacidade) com o texto "Incluído em O app inteiro".
- Estados: padrão, pressionado (ripple), desabilitado, **sem permissão** (chaves funcionam, mas o cartão mostra uma linha `warning` no topo: "Precisa da Acessibilidade para funcionar"), **app não instalado** (cartão em `onSurfaceVariant`, rótulo "Não instalado", chaves utilizáveis, para valer quando instalar, e desligadas por padrão. O TikTok vem marcado mesmo sem estar instalado).

### 4.4 Seletor do Explorar

Para opções de dois valores dentro de um item: no Explorar, "Só busca" (padrão) ou "Bloquear tudo". Aparece abaixo da chave "Explorar" só quando ela está ligada.
- `SingleChoiceSegmentedButtonRow` do M3 com dois `SegmentedButton`; selecionado = `secondaryContainer` + ícone `check`; altura 40 dp com alvo de 48 dp.
- Rótulo "Modo" à esquerda em bodyMedium `onSurfaceVariant`; se o texto ou a fonte crescer, o seletor desce para a linha de baixo, ocupando a largura toda.
- Com "Bloquear tudo", linha de apoio abaixo em bodyMedium `onSurfaceVariant`: "A busca de pessoas e assuntos deixa de funcionar".
- Pode ser `@ExperimentalMaterial3Api` na versão do projeto: aceitar o `@OptIn`.

### 4.5 Rodapé de ação

```
┌───────────────────────────────────────────────────────────┐ surfaceContainerHigh, raio 28, margem 12
│ 3 itens bloqueados             [  Quando bloquear  → ]    │ botão: gradiente, branco, altura 56
└───────────────────────────────────────────────────────────┘
```
- Fixo acima da barra de navegação do sistema (`WindowInsets.navigationBars`); o conteúdo tem padding inferior igual à altura do rodapé + 16 dp.
- Resumo à esquerda em bodyLarge (`onSurfaceVariant`); anuncia mudança com `liveRegion = Polite`.
- Botão: ícone `arrow_forward` à direita, rótulo labelLarge.
- Desabilitado (nada escolhido): botão `onSurface` 12% e texto 38%, resumo vira "Escolha pelo menos um item".
- Carregando (salvando): rótulo substituído por `CircularProgressIndicator` 20 dp branco; botão mantém a largura.

### 4.6 Barra de passos

Dois segmentos de 4 dp de altura, raio cheio, largura igual, 8 dp entre eles; feito = `primary`, a fazer = `surfaceContainerHighest`. TalkBack: "Passo 1 de 2".

### 4.7 Dias e horários

- **Dias**: 7 chips (`FilterChip`) quadrados 44 × 48 dp, letra única (D S T Q Q S S / S M T W T F S), `contentDescription` com o nome completo ("Segunda-feira, selecionado"). Selecionado = `primary` / `onPrimary`. Atalhos acima: "Todos os dias", "Dias úteis", "Fim de semana" (chips de texto).
- **Intervalo**: linha "Das 08:00 às 22:00", cada horário é um botão de texto (`schedule`) que abre o `TimePicker` do M3 em diálogo, formato 24 h em pt-BR e de acordo com o aparelho em inglês. Intervalo que passa da meia-noite mostra "(termina no dia seguinte)".
- Vários intervalos: lista com `delete` por linha e botão "Adicionar horário" (`add`).
- Erro: início = fim → texto `error` "Escolha horários diferentes".

### 4.8 Limite diário

- Valor grande em displaySmall com algarismos tabulares ("30 min") e botões `remove` / `add` (48 dp) em passos de 5 min; toque longo acelera. Sugestões em chips: 15, 30, 60 min.
- Faixa: 5 min a 4 h. Abaixo: "Hoje: 12 min usados" com `LinearProgressIndicator` (`primary`; passa a `warning` acima de 80%).
- Limite atingido: barra cheia em `error`, texto "Limite de hoje atingido. Libera às 00:00".

### 4.9 Campo de senha

- `OutlinedTextField`, raio 10, ícone à esquerda `password`, à direita botão `visibility` / `visibility_off` (48 dp, "Mostrar senha" / "Ocultar senha").
- Teclado: `KeyboardType.Password`. `imeAction = Done`.
- Na definição, o texto de apoio diz o que falta: "Mínimo de 10 caracteres", "Falta uma letra maiúscula", "Falta um número", "Falta um caractere especial".
- Estados: padrão (`outline`), foco (`primary` 2 dp), erro (`error` + texto de apoio "Senha incorreta. Tentativas restantes: 3"), bloqueado após erros (campo desabilitado + `lock_clock` + "Tente de novo em 00:59"), sucesso (fecha a tela, sem animação de check).
- Nunca preencher, sugerir nem salvar no autofill: os campos de senha ficam fora do preenchimento automático e sem `contentType`.

### 4.10 Aviso de permissão desligada

```
┌───────────────────────────────────────────────────────────┐ warningContainer, raio 16
│ [warning]  A Acessibilidade foi desligada                 │ titleSmall, onWarningContainer
│            O bloqueio de apps não funciona.               │ bodyMedium
│                                        [ Reativar ]       │ botão de texto (cor onWarningContainer)
└───────────────────────────────────────────────────────────┘
```
- Variantes: Acessibilidade (`accessibility_new`), otimização de bateria (`battery_saver`), notificações (`notifications_off`), DNS privado ausente (`dns`), VPN desconectada (`vpn_lock`).
- Com senha e filtro desligado por fora, a variante de DNS ou VPN diz "Navegadores bloqueados até religar o bloqueio de sites", com o botão "Religar".
- Detecção quebrada (`warning`): "O bloqueio do Instagram pode ter parado de funcionar", botão "Desbloquear o Instagram" (não pede senha, só afeta esse app).
- Sempre no topo da Início, acima do cartão de estado; mais de um aviso vira lista compacta "2 itens precisam de atenção" que expande.
- Não pode ser dispensado enquanto o problema existir.

### 4.11 Outros

- **Barra superior**: `TopAppBar` pequena, `arrow_back` à esquerda (48 dp, "Voltar"), título titleLarge. Sem sombra; ganha `surfaceContainer` quando rola.
- **Diálogos**: `AlertDialog` M3; ação destrutiva em `error`.
- **Snackbar**: `inverseSurface`; usado para "Bloqueio salvo" e "Pausa encerrada".
- **Folha inferior**: `ModalBottomSheet`, raio 24 no topo.

### 4.12 Tabela de ícones

| Uso | Material Symbols |
|---|---|
| Proteção ativa / marca do switch | `shield` / `shield_fill` |
| Senha de controle | `shield_lock`, `password`, `key` |
| Bloqueado / liberado | `lock`, `lock_open` |
| Espera de senha esquecida, tentativas | `lock_clock` |
| Sempre | `all_inclusive` |
| Horários | `schedule`, `calendar_month`, `event_repeat` |
| Limite diário | `timer`, `hourglass_top`, `timer_off` |
| Pausa | `pause_circle`, `play_circle` |
| Ver como fica | `play_circle` |
| Bloqueio genérico | `block` |
| Sites | `language`, `public_off` |
| DNS privado / VPN | `dns`, `vpn_lock`, `vpn_key` |
| Acessibilidade | `accessibility_new` |
| Administrador do dispositivo | `admin_panel_settings` |
| Bateria / notificações | `battery_saver`, `notifications_off` |
| Avisos | `warning`, `error`, `info`, `check_circle` |
| Navegação | `arrow_back`, `arrow_forward`, `chevron_right`, `close` |
| Ações | `add`, `remove`, `edit`, `delete`, `check` |
| Mostrar senha | `visibility`, `visibility_off` |
| Ajustes | `settings`, `dark_mode`, `light_mode`, `translate`, `help`, `history` |
| Apps (genéricos) | `smart_display`, `photo_camera`, `music_note`, `apps` |

---

## 5. Telas

Convenções dos esboços: `[ ]` botão, `[==(o)]` switch, `( )` opção de rádio, `▓` área com gradiente. Textos em pt-BR; todos em `composeResources/values/strings.xml` (inglês) e `values-pt/strings.xml` (pt-BR).

### 5.1 Onboarding e permissões

**O1 — Boas-vindas**
```
▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓  faixa 40% da altura, ícone shield 48dp branco
▓ BrainRotBlocker                ▓
▓ Bloqueie vídeo curto e sites   ▓
▓ que você não quer ver.         ▓
▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓
  [lock]   Escolha o que bloquear: Shorts, Reels, TikTok.
  [schedule] Sempre, em horários ou com limite por dia.
  [shield_lock] Alguém de confiança pode guardar a senha.
  [language] Sites adultos e maliciosos também.

                         [ Começar → ]
```

Ordem do primeiro uso: O1 boas-vindas, O2 permissões (com O3), O4 pronto, 5.3 o que, 5.4 quando, 5.6 sites, 5.7 senha, Início.

**O2 — Permissões (lista)**
```
← Permissões
Para bloquear, o app precisa de:
┌─────────────────────────────────────────────────┐
│ [accessibility_new] Acessibilidade    [Ativar >]│  para bloquear apps
│ [battery_saver] Sem limite de bateria [Ativar >]│  recomendada
│ [notifications_off] Notificações      [Ativar >]│  recomendada (Android 13+; ícone vira `check_circle` quando ativa)
└─────────────────────────────────────────────────┘
                    [ Continuar ]
```
- Ao voltar das configurações do sistema, a linha atualiza sozinha (`onResume`).
- Recusada: linha em `warning`, texto "Sem isso, os bloqueios de apps não funcionam", botão "Tentar de novo". "Continuar" segue habilitado: o bloqueio de sites e a senha funcionam sem ela.

**O3 — Divulgação da Acessibilidade (tela inteira, antes de abrir as configurações)**

Exigência da Play: divulgação dentro do app, separada de outras informações, antes do pedido, com aceite explícito e opção de recusar. Não pode ficar só na política de privacidade nem na loja.
```
← Uso da Acessibilidade
[accessibility_new 48dp]
Como o BrainRotBlocker usa a Acessibilidade

O que o app lê
- Qual app está aberto na tela.
- No YouTube e no Instagram: os elementos e os textos da tela. Isso
  inclui a tela de conversas do Instagram, com nomes, mensagens e o
  que está no campo de texto.
- No TikTok: usa só a informação de que o app está aberto.
- Nos navegadores: usa só a informação de que um deles está aberto,
  quando há senha e o bloqueio de sites foi desligado.

Para que
- Reconhecer Shorts, Reels, Explorar, "Para você" e os apps que você
  marcou.
- Deixar você ver um vídeo por vez no Instagram, sem passar para o
  próximo.

O que o app faz
- Volta uma tela ou vai para a tela inicial.
- No Android 13 ou anterior, também encerra em segundo plano o app
  que você bloqueou inteiro.
- No feed inicial, toca no logo do Instagram e em "Seguindo".
- No Explorar, se você escolher "Só busca", toca no campo de busca.
- Mostra uma mensagem curta na parte de baixo da tela.

Para onde vai
- O conteúdo das telas é usado na hora, no próprio aparelho. Não é
  guardado e nada sai do aparelho.

Você pode desligar quando quiser em Configurações > Acessibilidade.

[ Recusar ]                     [ Aceitar e abrir configurações ]
```
- Os dois botões com o mesmo tamanho; "Aceitar" com gradiente, "Recusar" contornado. Voltar ou sair da tela **não** conta como aceite.
- Recusar volta para O2 com a linha em `warning`; é possível aceitar depois.
- Tela com `verticalScroll`: o botão "Aceitar" só habilita depois de rolar até o fim se o texto não couber (com fonte grande).
- O texto é o da spec (3.1), que manda se houver diferença. A mesma estrutura serve para a divulgação da VPN (5.6).

**O4 — Pronto**: "Tudo pronto" + estado das permissões + `[ Criar meu bloqueio ]`.

Estados: carregando = não se aplica (telas locais); erro = permissão não abre (raro em alguns fabricantes) → texto com o caminho manual "Configurações > Acessibilidade > Apps instalados > BrainRotBlocker".

### 5.2 Início

**Proteção ativa**
```
BrainRotBlocker                                  [settings]
▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓
▓ [shield_fill]  Proteção ativa                ▓  raio 24
▓ 3 itens bloqueados · sites protegidos por DNS ▓
▓ [ Pausar ]  (botão contornado branco)         ▓
▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓
Bloqueio
┌──────────────────────────────────────────────┐
│ Shorts, Reels, TikTok          [timer] 30 min │ >
│ 12 de 30 min usados hoje  ███░░░░             │
└──────────────────────────────────────────────┘
Sites                                              >
│ [public_off] Adultos e maliciosos · DNS privado │
```
- Cartão do bloqueio (um só): resumo do que bloqueia, regra de tempo com ícone; "Ativo agora" em `success`, "Inativo até 22:00" em `onSurfaceVariant`.
- Editar pede a senha de controle, se houver.

**Estados**
- **Vazio** (nada marcado): cartão de estado neutro (`surfaceContainerHigh`, sem gradiente) "Nada bloqueado ainda" + texto "Escolha o que bloquear para começar" + `[ Criar bloqueio ]` com gradiente. Seção de sites mostra "Proteção de sites desligada · Configurar".
- **Carregando**: só na primeira abertura; sem skeleton, cartão de estado com `CircularProgressIndicator` pequeno se passar de 300 ms.
- **Erro / proteção quebrada** (permissão obrigatória desligada): avisos 4.10 no topo; cartão de estado vira `warningContainer`, ícone `warning`, "Proteção interrompida", ação "Resolver".
- **Pausada**: cartão em `tertiaryContainer`, ícone `pause_circle`, "Pausado · volta às 14:35" (contagem em algarismos tabulares), `[ Retomar agora ]`.
- **Desativado** (proteção desligada): cartão neutro "Proteção desligada", `shield` sem preenchimento, `[ Ligar ]` (não pede senha).

### 5.3 Bloqueio — passo 1: o que

```
← Bloqueio
▬▬▬▬▬  ─────                       barra de passos (1 de 2)
O que bloquear?                    headlineMedium

[apps] Apps que você usa mais já vêm marcados.   (aviso info, some ao tocar em fechar)

[ic] YouTube
┌ Shorts                       (i) [==(o)] ┐
└ O app inteiro                    [(o)==] ┘
Continua liberado: busca, inscrições, vídeos e música.

[ic] Instagram
┌ Reels                        (i) [==(o)] ┐
│ Explorar                         [==(o)] │
│ Modo        [✓ Só busca | Bloquear tudo] │
│ Feed "Para você"             (i) [(o)==] │
└ O app inteiro                    [(o)==] ┘
Continua liberado: mensagens, stories e posts de quem você segue.

[ic] TikTok
└ O app inteiro                    [==(o)] ┘
Não há modo parcial: o TikTok é todo vídeo curto.

┌ 3 itens bloqueados          [ Quando bloquear → ] ┐
```
- Ordem: apps instalados primeiro; não instalados no fim, recolhidos em "Outros apps (não instalados)".
- **Vazio** (nenhum dos apps instalado): mensagem "Nenhum dos apps suportados está instalado" + os cartões mesmo assim, para valer quando instalar.
- **Desativado**: sem permissão de Acessibilidade, aviso 4.10 no topo; a escolha funciona e salva.
- Carregando/erro: não se aplica (lista fixa + consulta local).

### 5.4 Bloqueio — passo 2: quando

```
← Bloqueio
▬▬▬▬▬  ▬▬▬▬▬                       (2 de 2)
Quando bloquear?

( ) [all_inclusive] Sempre
    Bloqueado o tempo todo.
( ) [schedule] Em horários
    Escolha dias e horas.
( ) [timer] Com limite diário
    Libera um tempo por dia e bloqueia depois.

── conteúdo da opção escolhida aparece aqui (expande 250 ms) ──
Em horários:   Dias [D][S][T][Q][Q][S][S]   Todos · Úteis · Fim de semana
               Das [08:00] às [22:00]   [delete]
               [+ Adicionar horário]
Limite diário: [ - ]  30 min  [ + ]    15 · 30 · 60
               Dias [D][S][T][Q][Q][S][S]

┌ Sempre · 3 itens                [ Salvar bloqueio ] ┐
```
- Opções como cartões de rádio (linha inteira clicável, `Role.RadioButton`, `selectableGroup`). Selecionado: borda 2 dp `primary` e fundo `secondaryContainer` opaco (sem transparência, para o contraste da tabela 2.4 valer).
- **Erro**: nenhum dia marcado → texto `error` abaixo dos dias e botão desabilitado; horário inválido (4.7).
- **Carregando**: salvando (4.5).
- Se houver senha de controle, só ligar chaves não pede senha; qualquer outra mudança salva pede.
- Nos dias não marcados do limite diário, nada é bloqueado; a tela diz isso abaixo dos dias.

### 5.5 Pausa temporária

Folha inferior a partir de "Pausar" na Início.
```
Pausar a proteção
Por quanto tempo?
┌─────────────────────────────────────────┐
│ ( ) 5 min                 Resta 1 hoje  │
├─────────────────────────────────────────┤
│ (•) 15 min                Resta 1 hoje  │
├─────────────────────────────────────────┤
│ ( ) 30 min                Resta 1 hoje  │
└─────────────────────────────────────────┘
Durante a pausa, os apps não são bloqueados. Sites continuam protegidos.
                          [ Pausar 15 min ]
```
- Tabela/lista selecionável em 3 linhas dentro de `Grupo`, com duração (`titleMedium`) à esquerda e saldo restante do dia à direita em algarismos tabulares (`tnum`). Altura ≥ 56 dp; com fonte > 1,3×, empilha em coluna.
- Pausar dentro das pausas permitidas é livre, mesmo com senha definida (aumentar a cota ou ligar "Sem limite" nos Ajustes exige senha).
- Ativa: Início no estado "Pausada" + notificação contínua "Pausado até 14:35" com ação "Retomar".
- Vem selecionada a de 15 min ou, se ela acabou, a primeira com pausa restante; linha sem pausa restante fica desabilitada.
- Sem limite: no lugar de "Resta X hoje" aparece "Sem limite".
- **Desativado**: sem pausa restante em nenhuma duração → linhas desabilitadas, "Você já usou as pausas de hoje"; todas as quantidades em 0 → "As pausas estão desligadas. Mude isso nos Ajustes."

### 5.6 Proteção de sites

**Escolha do modo**
```
← Proteção de sites
Bloquear sites adultos e maliciosos

┌ ( ) [dns] DNS privado                      Recomendado ┐
│   Usa um serviço de DNS que filtra esses sites.         │
│   + Não ocupa a VPN. Vale para o celular todo.          │
│   − Você configura uma vez nas Configurações (te guiamos)│
│   − Quem souber pode desligar nas Configurações. Com    │
│     senha, os navegadores ficam bloqueados até religar. │
│   − Navegadores com "DNS seguro" próprio podem escapar. │
└─────────────────────────────────────────────────────────┘
┌ ( ) [vpn_lock] VPN local                                ┐
│   Um filtro roda no próprio celular. Nada sai dele.     │
│   + Ligado com um toque, protegido pela senha.          │
│   − Ocupa a vaga de VPN: não dá para usar outra VPN junto.│
│   − Pode gastar um pouco mais de bateria.               │
│   − Se for desligada por fora e houver senha, os        │
│     navegadores ficam bloqueados até religar.           │
│   − Navegadores com "DNS seguro" próprio podem escapar. │
└─────────────────────────────────────────────────────────┘
( ) Desligado
                                   [ Continuar ]
```
- Os "+" e "−" usam `check` e `remove` 16 dp em `onSurfaceVariant`, não verde/vermelho.

**DNS privado guiado** (o app não consegue mudar sozinho nem abrir essa tela direto)
```
Configurar DNS privado            1 de 3
1. Copie o endereço:
   ┌ adult-filter-dns.cleanbrowsing.org  [content_copy] ┐   (provedor padrão)
2. Abra Configurações > Rede e internet > DNS privado
   (em alguns aparelhos: Conexões > Mais configurações)
3. Escolha "Nome do host do provedor" e cole.
              [ Abrir configurações ]
              [ Já configurei, verificar ]
```
- Verificar: o app testa se o DNS ativo é o esperado. **Carregando**: botão com progresso. **Erro**: "Ainda não está ativo. Confira se colou o endereço sem espaços." **Sucesso**: salva a escolha e libera o botão "Continuar", com `check_circle` `success` "Sites protegidos por DNS privado". Voltar sem verificar descarta a troca.
- Desligado depois: aviso 4.10 com `dns`.

**Provedor**: lista do catálogo da spec com o que cada um bloqueia; CleanBrowsing Adult vem marcado. Trocar pede senha.

**Lista pessoal** (só no modo VPN): campo para adicionar domínio, lista com `delete` por linha. Remover pede senha.

**VPN local**: setup sequencial — enquanto a VPN estiver desligada, exibe cartão `warningContainer` (`vpn_lock`) + eventuais conflitos + apenas o botão "Ligar VPN". Só após ligada exibe "VPN sempre ativa", "Lista pessoal", "Desligar VPN" e "Continuar". Divulgação no mesmo formato da O3 (o que passa pela VPN, que nada sai do aparelho), depois o diálogo do sistema. Recusada: "Sem a permissão de VPN este modo não funciona" + opção de escolher DNS.
- **Desativado** (outra VPN ativa): aviso "Outra VPN está ligada. Desligue-a ou use o DNS privado."
- **Conflito DNS estrito**: cartão `warningContainer` explicando que o DNS privado estrito contorna a VPN local e pode deixar a navegação mais lenta + botão "Abrir configurações".

### 5.7 Senha de controle

**Definir** (Ajustes > Senha de controle, ou fim do onboarding)
```
← Senha de controle
[shield_lock 40dp]
Passe o celular para quem vai guardar a senha.
Com ela definida, só quem sabe a senha pode desligar ou
afrouxar o bloqueio.
[ Senha              (visibility) ]
[ Repetir a senha    (visibility) ]
Mínimo de 10 caracteres, com letra maiúscula, número e
caractere especial.
                     [ Definir senha ]
```
- Erro: "As senhas não são iguais" ou o requisito que falta (4.9). Sucesso: snackbar "Senha definida" + tela segue para Início.
- Com senha definida, a tela só abre depois de digitar a senha atual, mesmo com a sessão liberada; Trocar e Remover não pedem de novo. Sair do app fecha a tela.

**Pedir** (tela inteira, ao tentar desligar, editar, mudar ajustes de proteção)
```
×
[lock 40dp]
Digite a senha de controle
Para alterar o bloqueio.                   (diz o que vai acontecer)
[ Senha             (visibility) ]
                    [ Confirmar ]
Esqueci a senha
```
- Outro motivo: "Para permitir mais pausas."
- Erro: 4.9 (tentativas, espera crescente com `lock_clock` e contagem).

**Esquecida (espera)**
```
← Esqueci a senha
[lock_clock 40dp]
Você pode remover a senha depois de uma espera de 48 horas
com o aparelho ligado.
Durante a espera, tudo continua bloqueado.
                [ Começar a espera ]
---- depois de iniciada ----
Senha removida em
  47:59:12                (displaySmall, algarismos tabulares)
[ Cancelar espera ]       (não precisa de senha)
```
- Fim da espera: notificação "A senha de controle foi removida" e Início normal.
- Se a senha for digitada certa durante a espera, a espera é cancelada.

### 5.8 Mensagem de bloqueio

Não há tela de bloqueio: o app volta sozinho (ou vai para a tela inicial) e mostra uma mensagem pequena.

```
        (app ou tela inicial, normalmente)

   ┌──────────────────────────────────────┐  inverseSurface, raio 16
   │ BrainRotBlocker bloqueou YT Shorts   │  bodyMedium, inverseOnSurface
   └──────────────────────────────────────┘  acima da barra de navegação
```
- 2 s, sem botão, sem capturar toques; desenhada como `TYPE_ACCESSIBILITY_OVERLAY` (sem permissão de sobrepor).
- O final muda conforme o bloqueado: "YT Shorts", "YouTube", "IG Reels", "IG Explorar", "IG Para você", "Instagram", "TikTok", "o navegador" (inglês: "BrainRotBlocker blocked {what}").
- Anunciada pelo TalkBack.
- O mesmo componente mostra o aviso do limite diário: "Falta 1 minuto do seu limite de hoje" / "1 minute left of today's limit".
- Se a mensagem falhar, a ação de voltar acontece do mesmo jeito.

### 5.9 Ajustes

```
← Ajustes
Proteção
  [shield_lock] Senha de controle          Definida   >
  [pause_circle] Pausas                     3 por dia  >
  [language] Proteção de sites           DNS privado  >
  [admin_panel_settings] Dificultar desinstalação  [==(o)]
     Para desinstalar, é preciso antes desativar o administrador do
     dispositivo nas Configurações; depois disso o app desinstala
     normalmente. Desligar aqui pede a senha.
  [history] Histórico                                  >   (só com senha)
Permissões
  [accessibility_new] Acessibilidade        Ativa     >
  [battery_saver] Bateria sem restrição     Desligada >   (warning)
Aparência
  [dark_mode] Tema           Sistema · Claro · Escuro   (segmentado)
  [translate] Idioma         Do aparelho               > (abre config de idioma do app; item só no Android 13+)
Sobre
  [help] Ajuda e limitações                            >
  [info] Versão 1.0.0 · Privacidade                    >
```
- Itens de Proteção pedem a senha antes de abrir, se houver senha, exceto Pausas e Proteção de sites: abrem livres e só pedem a senha ao salvar uma mudança que a exija (aumento ou "Sem limite" nas pausas; troca de método ou provedor nos sites, RN-41).
- **Pausas** (diálogo "Pausas por dia"): uma linha por duração (5, 15, 30 min) com [remove] n [add], de 0 a 5; chave "Sem limite" (ligada, as linhas somem e aparece em `warning` "Sem limite, a pausa pode virar uso constante e o bloqueio deixa de funcionar."); com senha, o texto "Diminuir é livre. Aumentar ou ligar Sem limite pede a senha."; [Cancelar] [Salvar]. Valor na linha: "N por dia", "Desligadas" ou "Sem limite".
- Item com problema: valor em `warning` com ícone.
- **Desativado**: "Dificultar desinstalação" desabilitado enquanto não houver senha ("Defina uma senha primeiro").
- **Histórico**: pede a senha; lista até 100 eventos com data e hora (Acessibilidade desligada, admin desativado, ajuste de hora, DNS ou VPN desligados, navegadores bloqueados, app desbloqueado por detecção quebrada, espera de senha iniciada). Vazio: "Nenhum evento".

---

## 6. Acessibilidade

- **Alvos**: mínimo 48 × 48 dp em tudo tocável (`minimumInteractiveComponentSize`); ícones de 24 dp têm área de 48. Distância entre alvos ≥ 8 dp.
- **TalkBack**:
  - Linha de lista inteira é um nó só (`mergeDescendants`) com o papel certo (Switch, RadioButton, Button).
  - Estados ditos em palavras: "Shorts, bloqueado" / "liberado"; não só "ligado".
  - Ícones com significado têm `contentDescription` traduzida; decorativos `null`.
  - Contagens regressivas anunciam só a cada minuto (texto oculto atualizado por minuto, `liveRegion` educado), não a cada segundo.
  - Títulos de tela marcados com `heading()`; ordem de leitura = ordem visual.
  - Avisos de permissão com `liveRegion = Polite` quando aparecem.
- **Fonte grande**: testar com 200% de escala. Nada de altura fixa em itens com texto; o seletor do Explorar e o rodapé passam a empilhar (rótulo acima, botão em largura cheia). Textos não cortam com reticências em botões; quebram linha.
- **Contraste**: tabela 2.4; nenhum texto abaixo de 4,5:1, nenhum controle abaixo de 3:1.
- **Cor não é o único sinal**: sempre ícone + texto.
- **Redução de movimento**: ver 3.6.
- **Modo escuro**: segue o sistema por padrão; escolha manual em Ajustes.
- **Somente retrato**: travado no manifesto (`screenOrientation="portrait"`); layouts testados de 320 dp a 480 dp de largura.

---

## 7. Pontos em aberto

1. **Ícone do app**: ainda não desenhado. Confirmar também se "BrainRotBlocker" é o nome final na interface.
2. **App não instalado**: chaves utilizáveis e desligadas por padrão, menos o TikTok, que vem marcado (4.3).
3. **Ordem do primeiro uso**: a de 5.1.

As dúvidas de regra que afetam telas estão na spec, seção 9.

---

## Apêndice: fontes consultadas

- Play, divulgação de Acessibilidade: https://support.google.com/googleplay/android-developer/answer/10964491
- Play, VpnService: https://support.google.com/googleplay/android-developer/answer/12564964
- CleanBrowsing (filtros e hostnames): https://cleanbrowsing.org/filters/
- DNS privado (caminho e hostnames): https://developers.cloudflare.com/1.1.1.1/setup/android/ · https://adguard-dns.io/en/public-dns.html
- Marca YouTube: https://developers.google.com/youtube/branding
- Material Symbols (Apache 2.0): https://github.com/google/material-design-icons
- `ColorScheme` M3: https://developer.android.com/reference/kotlin/androidx/compose/material3/package-summary
- Recursos no Compose Multiplatform: https://kotlinlang.org/docs/multiplatform/compose-multiplatform-resources-usage.html

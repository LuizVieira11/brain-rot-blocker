# Especificação — BrainRotBlocker

> **APROVADA pelo usuário em 2026-12-09. Congelada:** vale a regra "Especificação congelada" do `CLAUDE.md`.
> **Alterada com aprovação em 2026-12-10:** Reels um vídeo por vez (RN-08, RN-09), Explorar com dois modos (RN-10), fim do seletor de Reels em mensagens e etapas ordenadas por dificuldade (seção 7).
> Itens marcados **[NV]** não foram confirmados em fonte oficial e precisam de prova no aparelho ou de leitura da fonte antes de virar compromisso.

---

## 1. Objetivo, público e escopo

### 1.1 Objetivo
Um app Android que impede o consumo de vídeo curto com rolagem infinita (Shorts do YouTube, Reels do Instagram, TikTok) e o acesso a sites adultos e maliciosos. A pessoa abre o app, marca o que quer bloquear, escolhe quando, e pronto. Opcionalmente, um conhecido define uma senha para que quem está se controlando não consiga afrouxar o bloqueio por impulso.

### 1.2 Público
- Adultos que querem se controlar: ganhar tempo, largar o vício em vídeo curto ou em pornografia.
- O "conhecido" (amigo, cônjuge, padrinho de recuperação) que guarda a senha. Ele não precisa de conta nem de outro aparelho.
- **Não** é app de controle parental para crianças: o público é só adulto (3.6).

### 1.3 Escopo da primeira versão
1. Um único bloqueio (o que bloquear + quando), por recurso, via serviço de Acessibilidade:
   - YouTube: Shorts; app inteiro.
   - Instagram: Reels (aba bloqueada; um vídeo por vez fora dela), Explorar ("Só busca" ou "Bloquear tudo"), feed "Para você", app inteiro.
   - TikTok (e TikTok Lite): app inteiro.
2. Quando bloquear: sempre ligado, horários, limite diário, pausa temporária.
3. Bloqueio de sites adultos e maliciosos por DNS, à escolha do usuário: DNS Privado do Android (ativação guiada e verificada) ou VPN local só de DNS. Com senha definida, desligar o filtro por fora faz os navegadores irem para a tela inicial até religar (RN-58).
4. Senha de controle opcional, com saída por espera longa se esquecida.
5. Atrito para desinstalar: administrador do dispositivo com aviso.
6. Português (Brasil) e inglês, conforme o idioma do aparelho. Somente retrato, tema claro e escuro, sem emojis.
7. Android 9 ou mais novo (`minSdk 28`).

### 1.4 Fora de escopo (v1)
- iOS, desktop, extensão de navegador.
- Conta, servidor, sincronização entre aparelhos, aviso remoto ao conhecido.
- Impedir desinstalação, desativação da Acessibilidade, "forçar parada" ou "limpar dados" (proibido pela Play fora de controle parental/empresarial; decisão já tomada).
- Configurar o DNS automaticamente (exige `WRITE_SECURE_SETTINGS` ou device owner; ver 2.6).
- Esconder miniaturas de Shorts no feed do YouTube (só o player é bloqueado; ver RN-05).
- Clientes alternativos de YouTube (ReVanced, NewPipe etc.).
- Outros apps de vídeo curto (Kwai, Facebook Reels, Snapchat Spotlight).
- Leitura da barra do navegador (endereço digitado ou aberto).
- Modo avançado via ADB.
- Vários bloqueios com nome.
- Android 8 e anteriores.
- Estatísticas e gráficos de uso.

---

## 2. Viabilidade técnica por recurso

### 2.1 Mecanismo geral
Um `AccessibilityService` recebe eventos (`TYPE_WINDOW_STATE_CHANGED`, `TYPE_WINDOW_CONTENT_CHANGED`, `TYPE_VIEW_SCROLLED`) só dos pacotes-alvo, lê a árvore de nós da janela ativa, transforma em um modelo neutro (`NoTela`) e chama um **classificador puro** em `shared/commonMain` que devolve qual tela está aberta. Uma **função de decisão pura** combina tela, configuração e tempo e devolve a ação: nada, voltar, ir para a tela inicial.

- Ação padrão: `performGlobalAction(GLOBAL_ACTION_BACK)`. Se a tela bloqueada persistir após 2 voltas em 1,5 s (ex.: Short aberto por link, sem tela anterior no app), `GLOBAL_ACTION_HOME`.
- Mensagem pequena na parte de baixo da tela (RN-15), via janela `TYPE_ACCESSIBILITY_OVERLAY`, que o serviço de Acessibilidade pode criar sem a permissão de sobreposição (`SYSTEM_ALERT_WINDOW`). Não há tela de bloqueio.
- Padrão confirmado em projetos e artigos (Shorts-Blocker, FeedLock, artigo DEV de V. Pathak): casar `viewIdResourceName`/texto e dar "voltar". IDs reais de YouTube e Instagram **não** foram confirmados em código lido **[NV]**; serão levantados com `uiautomator dump` e com a captura do próprio serviço nas Etapas 2 a 5.

### 2.2 YouTube (`com.google.android.youtube`)
| Recurso | Como detectar | Fragilidade |
|---|---|---|
| Player de Shorts (aba Shorts, prateleira do feed, busca, canal, link externo) | IDs do player de Shorts (citados em artigos: `reel_player_page_container`, `reel_recycler` **[NV]**) | Alta. IDs mudam em redesenho; partes do YouTube são renderizadas por componentes internos (Litho/"eml") com pouca informação. |
| App inteiro | Pacote em primeiro plano | Baixa. |

- "Nenhuma possibilidade de ver Shorts" vale para o **player** no app oficial. Continuam fora de alcance, e a spec declara isso ao usuário: miniaturas no feed; prévia com reprodução automática na busca **[NV]**; `m.youtube.com/shorts/...` no navegador; clientes alternativos (fora de escopo); YouTube em TV/Chromecast.
- Busca, inscrições, vídeos longos e comentários continuam liberados.

### 2.3 Instagram (`com.instagram.android`)
| Recurso | Como detectar | Fragilidade |
|---|---|---|
| Aba Reels | ID da aba (artigo cita `tab_clips` **[NV]**) + visualizador de clips | Alta; artigo afirma que o Instagram muda IDs com frequência. |
| Reel aberto fora da aba Reels (Explorar, busca, Direct, perfil, feed) | Visualizador de clips; primeiro vídeo liberado, troca de item (rolagem do pager) dispara "voltar" | **Muito alta [NV].** Pode ser inviável se o Instagram não expuser a troca de item. |
| Explorar | Grade do Explorar sem busca digitada; no modo "Só busca", tocar no campo de busca | Alta. A busca fica dentro da aba Explorar; separar "grade" de "resultado de busca" depende da árvore real **[NV]**. |
| Feed "Para você" | Logo do Instagram visível no topo do feed inicial | Alta. Ação: tocar no logo e em "Seguindo" no menu (RN-11) **[NV]**. |
| App inteiro | Pacote em primeiro plano | Baixa. |

Continua liberado: Direct, perfis, stories, busca, publicações de quem a pessoa segue e um vídeo por vez (RN-09).

### 2.4 TikTok
Pacotes: `com.zhiliaoapp.musically`, `com.ss.android.ugc.trill`, TikTok Lite `com.zhiliaoapp.musically.go` **[NV]**. Só "app inteiro": o app é o próprio feed infinito. Baixa fragilidade.

**Limite do Android para "app inteiro" (vale também para YouTube e Instagram):** o bloqueio é mandar para a tela inicial a **cada** abertura, com a mensagem. No Android 9 a 13, o app também encerra o processo de segundo plano do app bloqueado (`ActivityManager.killBackgroundProcesses`, permissão `KILL_BACKGROUND_PROCESSES`). No Android 14+, essa chamada só encerra o próprio app (documentação de `ActivityManager`), então vale só a tela inicial, e o app bloqueado pode seguir ativo em segundo plano. Em qualquer versão ele pode continuar na lista de recentes.

### 2.5 Sites adultos e maliciosos

#### Opção A — DNS Privado do Android (Android 9+)
- O usuário escreve um hostname DoT em Configurações. O app **não** consegue escrever esse valor (ver 2.6), mas consegue **verificar**: `LinkProperties.isPrivateDnsActive()` e `getPrivateDnsServerName()` (documentados em developer.android.com; nível de API exato **[NV]**, presumido 28). Nome não nulo indica modo estrito com aquele host.
- **Não há intent público confirmado** para abrir a tela de DNS Privado: o `Settings.java` do AOSP (espelho GitHub `aosp-mirror/platform_frameworks_base`, ramo `main`, lido em 2026-12-09; o espelho pode estar defasado) não tem constante `ACTION_*` de DNS Privado. O app abre `Settings.ACTION_WIRELESS_SETTINGS` (Rede e internet) e guia os passos. O nome do menu varia por fabricante.
- Vantagens: não ocupa a vaga de VPN, sem serviço próprio rodando, sem custo de bateria do app.
- Limitações: não segue horários nem pausa (o app não controla o valor); o usuário pode desligar em Configurações (o app detecta e avisa, RN-53; com senha, os navegadores vão para a tela inicial, RN-58); se o servidor cair, o modo estrito deixa o aparelho sem internet **[NV]**; navegador com "DNS seguro" próprio pode contornar (2.5.3).

#### Opção B — VPN local só de DNS
- `VpnService` cria uma interface com rota só para um IP de DNS fictício; o sistema passa a mandar as consultas DNS para ela; o app encaminha cada consulta ao provedor por **DoT (TLS, porta 853)**, com validação de certificado, e devolve a resposta. Nenhum outro tráfego passa pelo app.
- Encaminhar em DoT, e não em UDP aberto, atende à exigência da Play de criptografar dados do túnel e evita que a operadora veja ou altere as consultas.
- Lentidão: cada consulta nova soma o tempo de ida e volta do DoT; com cache respeitando o TTL, o impacto em navegação comum tende a ser pequeno **[NV — medir na Etapa 10]**. O restante do tráfego não passa pela VPN, então velocidade de download e streaming não mudam.
- Quebra de apps: a VPN ocupa a **única vaga** de VPN do Android (confirmado: "The existing interface is deactivated when a new one is created", doc do `VpnService`; README do NetGuard). Se o usuário ligar outra VPN (trabalho, privacidade), a nossa cai. Alguns apps (bancos, jogos, streaming) estranham VPN ativa **[NV]**. Com "Bloquear conexões sem VPN" ligado, uma falha do serviço deixa o aparelho sem internet.
- Não segue horários nem pausa: os sites ficam sempre bloqueados (RN-57).
- Bateria: só acorda quando há consulta DNS **[NV — medir]**.

#### 2.5.1 Provedores DNS gratuitos (pesquisa de 2026-12-09)
| Provedor | Hostname DoT | IPs (modo VPN) | Bloqueia | YouTube | Privacidade | Brasil | Observação |
|---|---|---|---|---|---|---|---|
| **CleanBrowsing Adult** | `adult-filter-dns.cleanbrowsing.org` | 185.228.168.10, 185.228.169.11 | Adulto, malware, phishing; SafeSearch Google e Bing | **Não força** modo restrito | Grátis: sem log de dados pessoais (IP); agregados anônimos guardados sem prazo (cleanbrowsing.org/privacy) | **[NV]** | Plano grátis com limite de vazão citado por terceiros **[NV]** |
| CleanBrowsing Family | `family-filter-dns.cleanbrowsing.org` | 185.228.168.168, 185.228.169.168 | Acima + proxies/VPN e sites mistos (ex.: Reddit) | **Força modo restrito** (esconde vídeos e comentários) | Igual | **[NV]** | Conflita com "vídeos continuam liberados" |
| Cloudflare for Families | `family.cloudflare-dns.com` | 1.1.1.3, 1.0.0.3; 2606:4700:4700::1113, ::1003 | Adulto e malware | **[NV]** | Resolvedor 1.1.1.1: logs apagados em até 25 h; se vale para o Families **[NV]** | Datacenter em São Paulo **[NV]** | Rede grande, baixa latência provável |
| AdGuard DNS Family | `family.adguard-dns.com` | 94.140.14.15, 94.140.15.16 | Adulto, anúncios, rastreadores, SafeSearch; malware **[NV]** | **[NV]** | Público: sem dados pessoais segundo a política | **[NV]** | Bloquear anúncios pode quebrar links patrocinados |
| Quad9 | `dns.quad9.net` | 9.9.9.9, 149.112.112.112 | Só malware | — | — | **[NV]** | Não serve: não bloqueia adulto |
| NextDNS | por perfil **[NV]** | por perfil | Configurável | Configurável | **[NV]** | **[NV]** | Exige conta; grátis até 300 mil consultas/mês; excede o "abrir e pronto" |
| Control D (Family) | `<perfil>.freedns.controld.com` **[NV]** | **[NV]** | Adulto, malware, drogas etc. | **[NV]** | Diz não guardar histórico individual | **[NV]** | Hostname exato não confirmado |
| OpenDNS FamilyShield | sem DoT encontrado | 208.67.222.123, 208.67.220.123 | **[NV]** | — | — | — | Fora (sem DoT) |
| Mullvad Family | `family.dns.mullvad.net` | 194.242.2.6 | — | — | — | — | Fora: a Mullvad anunciou o fim do DNS público em 2026-11-02 |

**Padrão sugerido:** CleanBrowsing **Adult** (bloqueia adulto, malware e phishing sem forçar o modo restrito do YouTube). Os demais do catálogo, como Cloudflare for Families, podem ser escolhidos.

#### 2.5.2 Lista pessoal de sites
DNS Privado com provedor público não aceita lista própria. Lista pessoal só é possível no modo VPN (o app responde NXDOMAIN antes de consultar o provedor).

#### 2.5.3 Furos conhecidos do bloqueio por DNS (declarados ao usuário)
- Chrome com "Usar DNS seguro" em provedor personalizado e Firefox com DoH próprio fazem as consultas por fora do sistema e da VPN **[NV para o comportamento atual]**. Com dispositivo gerenciado ou controle parental, o Chrome desativa o recurso (ajuda do Chrome, answer/10468685).
- Acesso por IP direto, VPN de terceiros e navegadores com proxy embutido.
- Esses furos entram no roteiro de teste manual como "contorno conhecido".

#### 2.5.4 Navegadores
O app **não** lê a barra de endereço (fora de escopo). Dos navegadores, usa só qual app está aberto, e só para a regra RN-58.

### 2.6 Configurar o DNS automaticamente: confirmado como inviável na Play
- `android.permission.WRITE_SECURE_SETTINGS` tem `protectionLevel="signature|privileged|development|role|installer"` (AOSP `core/res/AndroidManifest.xml`, espelho `aosp-mirror`, `main`, lido em 2026-12-09). Um app da Play só a obtém por `adb shell pm grant` (nível `development`), root ou sendo app de sistema.
- `Settings.Global.PRIVATE_DNS_MODE` (`"private_dns_mode"`) e `PRIVATE_DNS_SPECIFIER` (`"private_dns_specifier"`) são `@hide` (mesmo espelho, `Settings.java`).
- O caminho oficial, `DevicePolicyManager.setGlobalPrivateDnsModeSpecifiedHost`, exige API 29+ e **device owner** (aparelho provisionado do zero ou via ADB; falha com usuários secundários).
- Conclusão: a ativação é guiada e verificada. Não há "modo avançado via ADB".

### 2.7 Matriz por versão do Android (`minSdk 28`, Android 9)
O build ainda declara a versão antiga (`android-minSdk` em `gradle/libs.versions.toml`); mudar para 28 faz parte da primeira etapa de código (Etapa 1).

| Versão | API | Acessibilidade | DNS Privado | VPN local | Observações |
|---|---|---|---|---|---|
| 9 | 28 | Sim | Sim | Sim | `LinkProperties` de DNS Privado (API **[NV]**) |
| 10–12 | 29–32 | Sim | Sim | Sim | Device owner pode definir DNS (fora de escopo) |
| 13 | 33 | Sim, com "configurações restritas" para APK instalado fora de loja | Sim | Sim | `POST_NOTIFICATIONS`; instalação pela Play não é afetada |
| 14 | 34 | Sim | Sim | Sim | Tipos de serviço em primeiro plano; tipo exigido para a VPN **[NV]**. Um app não encerra outro (2.4); no 9 a 13 o processo de fundo é encerrado (RN-07) |
| 16 | 36 | Sim; apps sem `isAccessibilityTool` não leem views marcadas como sensíveis (`accessibilityDataSensitive`) **[NV no detalhe]** | Sim | Sim | YouTube/Instagram dificilmente marcam o feed como sensível **[NV]** |
| 17 | 37 | **Risco:** notícias (The Hacker News, 03/2026 e 10/2026) dizem que o Modo de Proteção Avançada revoga e impede Acessibilidade de apps que não são ferramentas de acessibilidade **[NV em fonte oficial]** | Sim | Sim | Com o modo ligado, o bloqueio de vídeo curto deixa de funcionar; o app detecta e avisa (RN-32) |

### 2.8 Contagem de tempo (limite diário)
O próprio serviço de Acessibilidade conta o tempo em tela bloqueável (amostragem, RN-25). Assim **não** é preciso `PACKAGE_USAGE_STATS` (outra permissão especial e outra explicação). Como a decisão é recalculada a cada evento e a cada amostra, **não** são necessários alarmes exatos (`SCHEDULE_EXACT_ALARM`).

### 2.9 Detecção quebrada após atualização
Os apps-alvo atualizam com frequência e os IDs mudam. Mitigação (RN-13): o classificador também reconhece telas "seguras" conhecidas de cada app (ex.: início do YouTube, feed do Instagram). Se, depois de uma mudança de `versionCode` do app-alvo, o serviço passar um tempo de uso sem reconhecer **nenhuma** tela conhecida, marca "detecção possivelmente quebrada" e avisa. As assinaturas ficam em dados versionados em `commonMain`; atualizá-las exige nova versão do BrainRotBlocker (sem servidor). Enquanto isso, o usuário pode desbloquear só o app afetado, sem senha (RN-16).

---

## 3. Conformidade com a Google Play

### 3.1 Acessibilidade (Política de uso da API de Acessibilidade — support.google.com/googleplay/android-developer/answer/10964491)
- O app **não** pode declarar `isAccessibilityTool` (reservado a apps cuja função principal é apoiar pessoas com deficiência; bem-estar digital e controle parental não se qualificam).
- Exigido e incorporado:
  1. **Divulgação em destaque dentro do app**, separada de outras, antes de levar à tela de Acessibilidade, dizendo o que é lido, para quê, o que o app faz e que nada sai do aparelho. Botões "Aceitar e abrir configurações" e "Recusar". Recusar mantém o app utilizável para sites (RN-62). A divulgação precisa ser exata: o serviço **recebe** o conteúdo da tela, inclusive as conversas do Instagram (a conversa é uma das telas do Instagram que o serviço recebe). Texto:

     ```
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
     ```
  2. **Descrição do serviço** no XML do serviço (`android:description`) coerente com a divulgação.
  3. **Listagem na Play** citando o uso da Acessibilidade.
  4. **Declaração no Play Console** com vídeo mostrando a divulgação, a aceitação e a recusa. Mandar navegadores para a tela inicial (RN-58) é parte do uso declarado. Mudança de uso exige nova declaração.
- Proibido: impedir desativar ou desinstalar. O app só detecta e avisa (RN-32, RN-45).
- **Ações autônomas (confirmado no texto oficial de answer/10964491, lido em 2026-12-09):** "Any use of the Accessibility API that enables an app to autonomously initiate, plan, and execute actions or decisions is strictly prohibited. This does not prohibit deterministic, rule-based automation, where behavior follows a static, human-defined script (for example, 'If Trigger X occurs, perform Action Y')." A mesma política exige que ações feitas em nome do usuário tenham "propósito estreito e claramente entendido". O mecanismo do app é exatamente esse caso permitido: o usuário define a regra (bloquear Shorts nos horários X) e o serviço executa uma ação fixa (voltar, ir ao início, clicar em "Seguindo", tocar no campo de busca do Explorar, encerrar o processo de fundo do app bloqueado inteiro no Android 9 a 13) quando a tela é detectada. Para manter isso inequívoco: (a) toda ação deriva de uma regra visível que o usuário ligou (RN-28); (b) o conjunto de ações é fechado (`Acao` em 6.1) e nenhuma é escolhida por modelo, aprendizado ou heurística de "intenção"; (c) a divulgação (O3 do `DESIGN.md`) diz quais ações o app executa. Data de vigência dessa redação **[NV]**. Não há plano B caso a revisão da Play objete à ação "voltar" (decisão do usuário).
- **Risco:** um anúncio de política de 2026-10-29 (answer/18100766) "esclarece o uso de `isAccessibilityTool`" com prazo de 30 dias; o texto não foi lido **[NV]**. Precisa ser lido antes da Etapa 1.

### 3.2 VpnService (Política de permissões — answer/16558241 e answer/12564964)
- Permitido quando a VPN é funcionalidade principal em categorias como controle parental, segurança do dispositivo, ferramentas de rede. Em qual categoria "filtro de conteúdo para autocontrole" se encaixa **[NV]** — candidata: segurança do dispositivo (bloqueio de malware) e controle parental.
- Exigido: documentar na listagem, criptografar até o fim do túnel (DoT, 2.5), divulgação e consentimento, declaração no Play Console. Proibido usar a VPN para anúncios ou para coletar dados.

### 3.3 Administrador do dispositivo
- Não se achou política específica da Play **[NV]**. A doc Android marca políticas de admin como obsoletas a partir do Android 9 quando usadas por admin comum; o app **não usa nenhuma política** (`<uses-policies/>` vazio, ou o mínimo aceito pelo sistema **[NV]**): serve só para que a desinstalação exija desativar o admin antes, com o texto de aviso de `onDisableRequested`.
- Divulgação: explicar na ativação o que o admin faz e como removê-lo.
- É só atrito: desativado o administrador nas Configurações, o app desinstala normalmente. Não há trava.
- Nota sobre a leitura da política: a ajuda do AppBlock mostra um modo estrito que bloqueia a desinstalação (fonte informada pelo usuário, URL não registrada **[NV]**). A leitura acima, de que a Play proíbe isso, pode ser forte demais. A decisão de só atrito continua valendo.
- Efeito colateral esperado: enquanto o admin está ativo, o Configurações desativa "Limpar dados" e possivelmente "Forçar parada" **[NV]** — isso protege a senha contra apagar os dados do app.

### 3.4 Permissões evitadas
`SYSTEM_ALERT_WINDOW` (substituída por `TYPE_ACCESSIBILITY_OVERLAY`), `PACKAGE_USAGE_STATS` (2.8), `QUERY_ALL_PACKAGES` (substituída por `<queries>` com os pacotes-alvo), `SCHEDULE_EXACT_ALARM` (2.8), `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` (o app só abre a tela de otimização de bateria).

### 3.5 Dados e privacidade
- Nada do que a pessoa vê ou navega é guardado ou enviado. O classificador processa a árvore em memória; só a classificação é usada. Build de release não registra conteúdo de outros apps em log.
- Consultas DNS vão ao provedor escolhido (terceiro), diretamente do aparelho: isso vai na política de privacidade e na "Segurança dos dados" **[NV como declarar]**.
- Política de privacidade pública obrigatória, hospedada no GitHub Pages. `android:allowBackup` passa a `false`, para que a senha e a configuração não sejam restauradas em outro aparelho nem por backup.

### 3.6 Público-alvo
Declarar público adulto (18+), e só adulto. Mirar crianças traria a política de Famílias e muda a exceção de controle parental.

---

## 4. Fluxos e telas

Navegação por estado em Compose, sem biblioteca. Retrato, claro e escuro, gradiente azul, ícones Material Symbols em `composeResources`, alvos de toque ≥ 48 dp. Detalhes visuais ficam em `DESIGN.md`.

### 4.1 Primeiro uso (ordem aprovada)
1. **Boas-vindas**: o que o app faz, em uma tela.
2. **Permissões**: Acessibilidade, notificações e otimização de bateria. A Acessibilidade passa antes pela **divulgação** (3.1) → Configurações de Acessibilidade → volta ao app, que verifica se o serviço está ligado. Recusar não impede de continuar (RN-62).
3. **Pronto**: permissões resolvidas; botão "Criar meu bloqueio".
4. **Bloqueio, passo 1 de 2 ("O que bloquear")** (referência: ShortStop):
   - Cartão por app do catálogo; apps instalados vêm pré-selecionados, o TikTok vem marcado mesmo sem estar instalado e os não instalados aparecem com "Não instalado" (RN-02).
   - YouTube: chaves "Shorts", "App inteiro".
   - Instagram: "Reels", "Explorar" (ligada, mostra "Só busca | Bloquear tudo"), "Feed Para você", "App inteiro".
   - TikTok: "App inteiro".
   - Texto por app: "Continua liberado: busca, inscrições, vídeos..." (YouTube) e "Continua liberado: Direct, perfis, stories, busca" (Instagram; com "Bloquear tudo", avisa que a busca deixa de funcionar).
   - Rodapé fixo: "N itens bloqueados" (RN-03) e botão "Quando bloquear".
5. **Bloqueio, passo 2 de 2 ("Quando bloquear")**: opções exclusivas "Sempre ligado", "Horários" (editor de faixas e dias), "Limite diário" (minutos e dias). Botão "Ativar".
6. **Bloquear sites?** Explica DNS Privado x VPN local x Nenhum, com limitações de cada um.
7. **Senha de controle (opcional)**: "Peça a alguém de confiança para criar a senha." Depois oferece o administrador do dispositivo.
8. **Início**.

### 4.2 Início (status)
- Estado geral ("Protegido", "Protegido parcialmente", "Desligado") e lista do que falta: Acessibilidade desligada, detecção possivelmente quebrada, DNS não verificado ou VPN desligada, navegadores bloqueados (RN-58), otimização de bateria ativa (RN-63).
- Detecção possivelmente quebrada: botão para desbloquear só o app afetado, sem senha (RN-16).
- Resumo do bloqueio, que é um só (itens e quando), com botão "Editar" (pede senha, se houver).
- Limite diário: minutos restantes hoje.
- Botão "Pausar" com as durações e quantas restam hoje de cada uma, "Sem limite" ou "pausas desligadas" (RN-27); durante a pausa, contagem regressiva e "Retomar agora".
- Acesso a: Sites, Senha, Pausas, Histórico (só com senha, RN-46), tema, idioma, Sobre/privacidade.

### 4.3 Sites
- DNS Privado: hostname com botão "Copiar", passos ilustrados, botão "Abrir configurações", e ao voltar "Verificar" (RN-52) com o resultado em linguagem simples; a troca ou ativação só é salva ao confirmar "Verificar" (`VERIFICADO`), que libera o botão "Continuar".
- VPN local: botão "Ligar" → consentimento do sistema → status; sugestão de ligar "VPN sempre ativa" em Configurações.
- Provedor: lista do catálogo com o que cada um bloqueia.
- Lista pessoal (só no modo VPN).

### 4.4 Senha
- Criar (duas vezes), trocar, remover, "Esqueci a senha" com contagem regressiva (RN-44).
- Com senha definida, a tela só abre depois de digitar a senha atual, sempre, mesmo com a sessão liberada (RN-42); trocar e remover não pedem de novo. Sair do app fecha a tela.
- Teclado de senha com aviso de tentativas restantes e tempo de espera (RN-43).

### 4.5 Fora do app
- Mensagem pequena na parte de baixo da tela ao bloquear, dizendo o que foi bloqueado (RN-15).
- Notificações: detecção possivelmente quebrada; 1 min restante do limite diário (RN-24) e da pausa (RN-27); administrador desativado (RN-45); bloqueio de sites desligado (e, com senha, que os navegadores estão bloqueados); VPN derrubada por outra VPN ou contornada por DNS Privado estrito; pausa ativa, com a ação "Retomar"; fim da espera de senha esquecida.

---

## 5. Regras de negócio

Convenções: **TMA** = tempo monotônico acumulado (RN-29), em ms, que só avança com o aparelho ligado e não é afetado por mudança de relógio. "Hora local" = hora do fuso atual do aparelho no instante da avaliação. Toda regra que depende de tempo recebe `agoraEpochMs`, `offsetFusoMin` e `tma` como parâmetros (funções puras).

### 5.1 Alvos e detecção
- **RN-01 Catálogo.** Alvos da v1: YouTube `com.google.android.youtube` (Shorts, App inteiro); Instagram `com.instagram.android` (Reels, Explorar, Para você, App inteiro); TikTok `com.zhiliaoapp.musically`, `com.ss.android.ugc.trill`, `com.zhiliaoapp.musically.go` (App inteiro, um único cartão "TikTok").
- **RN-02 Pré-seleção.** No primeiro uso, cada app instalado do catálogo vem com os recursos padrão ligados: YouTube Shorts, Instagram Reels, TikTok app inteiro. O TikTok vem marcado mesmo sem estar instalado, para já nascer bloqueado. App não instalado: cartão com "Não instalado", chaves utilizáveis e, fora o TikTok, desligadas; o que for ligado passa a valer quando o app for instalado.
- **RN-03 Contagem.** "N itens bloqueados" = número de chaves ligadas, sendo que "App inteiro" ligado conta 1 e as demais chaves daquele app não somam. O modo do Explorar não é item. N = 0 desabilita "Quando bloquear".
- **RN-04 App inteiro.** Ligado: as outras chaves do app aparecem ligadas e desabilitadas. Desligado: voltam ao valor anterior.
- **RN-05 Shorts.** Com bloqueio vigente (RN-28) e Shorts ligado, se a tela classificada for o player de Shorts do YouTube, a ação é sair dele (RN-06), qualquer que seja a origem (aba, feed, busca, canal, link, notificação).
- **RN-06 Ação de saída.** Primeiro `GLOBAL_ACTION_BACK`. Se a mesma tela bloqueada for classificada de novo após 2 voltas em até 1,5 s, `GLOBAL_ACTION_HOME`. Toda saída mostra a mensagem de RN-15. Não dispara mais de uma ação a cada 400 ms (evita laço). Não há tela de bloqueio nem botão sobre o app bloqueado.
- **RN-07 App inteiro.** Com bloqueio vigente, app marcado como inteiro em primeiro plano → `GLOBAL_ACTION_HOME` + mensagem, a cada abertura. No Android 9 a 13 (API 28 a 33), em seguida `killBackgroundProcesses` no pacote bloqueado; no 14+, só a tela inicial (2.4). Só esta regra encerra processo: a ida ao início da RN-06 e da RN-58 não encerra nada.
- **RN-08 Reels.** Com bloqueio vigente (RN-28) e Reels ligado, a aba Reels sai logo ao entrar (RN-06).
- **RN-09 Um vídeo por vez.** Com bloqueio vigente e Reels ligado, um Reel aberto de fora da aba Reels (Explorar, busca, conversa, perfil ou feed) é liberado **só no primeiro vídeo**. Qualquer troca de vídeo (rolagem do pager ou mudança do item visível) → `GLOBAL_ACTION_BACK`. Abrir outro vídeo pela tela anterior libera de novo. **[NV — viabilidade]**
- **RN-10 Explorar.** Chave com dois modos. **Só busca** (padrão ao ligar a chave): ao ver a grade, o app toca no campo de busca; se não achar o campo, ou se a pessoa voltar da busca para a grade, sai do Explorar (RN-06). Campo de busca e resultados de contas, áudios e hashtags continuam liberados. **Bloquear tudo:** sai ao entrar no Explorar (RN-06), e a tela de configuração avisa que a busca deixa de funcionar. Com a chave desligada, o Explorar é liberado. Vídeos abertos a partir do Explorar seguem a RN-09. **[NV]**
- **RN-11 Para você.** É uma chave própria, que o usuário liga ou não (desligada por padrão). Ligada: no feed inicial, tocar no logo do topo e depois em "Seguindo" no menu. Se o logo não existir, não fazer nada. Se o menu não tiver a opção, fechá-lo com `GLOBAL_ACTION_BACK` e não tentar de novo naquela visita. **[NV]**
- **RN-12 Desempenho.** O serviço só recebe eventos dos pacotes-alvo ativos na configuração e, enquanto RN-58 estiver ativa, dos navegadores (lista atualizada quando a configuração ou o estado muda). Eventos do mesmo pacote são agrupados em janelas de 250 ms. Classificar uma árvore de até 2.000 nós leva < 20 ms no host de teste.
- **RN-13 Detecção quebrada.** Por app-alvo, guarda o `versionCode` visto por último e o TMA da última tela reconhecida (bloqueável ou segura). Se o app ficou ≥ 3 min de TMA em primeiro plano, em ≥ 2 sessões, sem nenhuma tela reconhecida, marca "detecção possivelmente quebrada" para aquele app, mostra no Início e notifica uma vez por `versionCode`. Uma tela reconhecida desmarca. O app nunca passa a bloquear mais por causa disso; ele avisa e oferece RN-16.
- **RN-14 Privacidade da detecção.** Nenhum texto, ID ou conteúdo da árvore é persistido ou enviado. Build debug pode exportar a árvore para criar fixtures, só com uma chave de desenvolvedor ligada.
- **RN-15 Mensagem de bloqueio.** Pequena, na parte de baixo da tela, por 2 s, sem botões e sem capturar toques. Diz o que foi bloqueado: "BrainRotBlocker bloqueou {o quê}" (em inglês, "BrainRotBlocker blocked {what}"). Valores: `YT_SHORTS` "YT Shorts"; `YT_APP` "YouTube"; `IG_REELS` "IG Reels"; `IG_EXPLORAR` "IG Explorar"; `IG_PARA_VOCE` "IG Para você"; `IG_APP` "Instagram"; `TIKTOK_APP` "TikTok"; navegador (RN-58) "o navegador".
- **RN-16 Desbloqueio por detecção quebrada.** Para um app marcado como "detecção possivelmente quebrada" (RN-13), o Início oferece desbloquear **só esse app**, sem pedir senha, mesmo com senha definida: as chaves dele são desligadas e as dos outros apps não mudam. Ligar de novo é livre (RN-41). Sem a marca, a oferta não existe: só vale quando a detecção não reconhece nada; bloqueio errado (tela liberada tratada como bloqueada) não oferece.

### 5.2 Quando bloquear
- **RN-20 Modos.** Exatamente um: SEMPRE, HORÁRIOS ou LIMITE_DIÁRIO. A pausa (RN-27) se sobrepõe a qualquer um.
- **RN-21 Faixas de horário.** Cada faixa tem início, fim (minutos do dia, passo de 5 min) e conjunto de dias da semana (≥ 1). Início inclusivo, fim exclusivo. `fim > início`: vale no próprio dia. `fim < início`: cruza a meia-noite e pertence ao dia do **início** (sex 22:00–02:00 vale de sex 22:00 a sáb 01:59). `fim == início` é inválido. Faixas podem se sobrepor; vigente se qualquer uma vale. Máximo de 10 faixas.
- **RN-22 Avaliação de horário.** Usa hora local e dia da semana locais no instante da avaliação. Em mudança de horário de verão a faixa pode durar uma hora a mais ou a menos; é aceito.
- **RN-23 Limite diário — valor e dias.** De 5 a 240 min, passo de 5. Compartilhado por todos os itens marcados (não é por app). Vale nos dias da semana escolhidos (≥ 1; padrão: todos). Em dia não marcado nada é bloqueado.
- **RN-24 Limite diário — efeito.** Em dia marcado, até o consumo do dia atingir o limite, nada é bloqueado; ao atingir, tudo o que está marcado fica bloqueado até a virada (RN-26). Com 1 min restante, uma mensagem pequena em tela e uma notificação (`IMPORTANCE_DEFAULT`) avisam uma vez: "Falta 1 minuto do seu limite de hoje" (em inglês, "1 minute left of today's limit").
- **RN-25 Limite diário — contagem.** Conta o tempo com uma tela de item marcado em primeiro plano (no "app inteiro", qualquer tela daquele app) e tela do aparelho ligada. Amostra a cada 5 s enquanto houver tela contável; intervalo entre amostras > 30 s não conta. O consumo é persistido a cada amostra.
- **RN-26 Virada do dia.** O consumo pertence à data local da amostra; à 00:00 local o consumo do novo dia começa em zero. Sessão que cruza a meia-noite: o que veio antes de 00:00 conta no dia anterior, o resto no novo dia. Limite esgotado às 23:50 libera às 00:00. Exceção: RN-30.
- **RN-27 Pausa.** Durações 5, 15 ou 30 min. A pessoa escolhe quantas pausas de cada duração pode usar por dia local, de 0 a 5 de cada (todas em 0 desliga as pausas) ou "Sem limite" (quantas quiser, cada uma com uma dessas durações). "Sem limite" mostra o aviso de que isso pode virar uso constante e tornar o bloqueio ineficaz. Padrão: uma de cada (3 por dia). O que já foi usado no dia não zera ao mudar a configuração. Com senha definida, aumentar uma quantidade ou ligar "Sem limite" exige senha; diminuir é livre. Medida em TMA (reiniciar o aparelho não a encerra; o tempo desligado não conta). Durante a pausa nada do bloqueio de apps vale. A pausa não afeta os sites (RN-57) nem libera os navegadores da RN-58. "Retomar agora" encerra na hora. Pausar dentro das pausas permitidas não exige senha, mesmo com senha definida. A pausa não consome o limite diário. Ao faltar 1 min para o fim da pausa, uma mensagem pequena em tela (se a Acessibilidade estiver ativa) e uma notificação (`IMPORTANCE_DEFAULT`) avisam uma vez por pausa.
- **RN-28 Decisão.** `vigente = protecaoLigada && !pausaAtiva && (modo == SEMPRE || (modo == HORÁRIOS && algumaFaixaVale) || (modo == LIMITE_DIÁRIO && hojeMarcado && consumoHoje >= limite))`. Bloqueia a tela se `vigente` e a tela corresponde a item marcado (RN-05 a RN-11). A RN-58 é avaliada à parte.
- **RN-29 Tempo monotônico acumulado.** A cada amostra ou evento, `TMA += max(0, elapsedRealtime − ultimoElapsed)` quando o `BOOT_COUNT` não mudou; no primeiro registro após reiniciar, `TMA += elapsedRealtime` (conta o tempo desde o boot, não o tempo desligado). TMA nunca diminui e é persistido.
- **RN-30 Ajuste manual de hora ou fuso.** Ao receber mudança de hora com "Data e hora automáticas" desligado e discrepância `|Δparede − Δmonotônico| > 2 min`, ou mudança de fuso com "Fuso automático" desligado, o app marca "ajuste suspeito" por 24 h de TMA. Enquanto marcado: (a) o limite diário só zera por mudança de data se já passaram ≥ 20 h de TMA desde o último zeramento; (b) com senha definida, o modo HORÁRIOS passa a valer como SEMPRE. Mudanças com hora/fuso automáticos ligados (viagem, correção da rede) não marcam nada. Mudar a data para um dia não marcado do limite diário não é coberto (aceito).
- **RN-31 Data que volta.** Se a data local atual for anterior à data do último consumo (viagem para oeste, relógio atrasado), o consumo não zera e continua somando no registro existente até a data local passar dele.
- **RN-32 Proteção interrompida.** Ao abrir o app ou ao reconectar o serviço, se a Acessibilidade estiver desligada ou impedida pelo sistema (ex.: Proteção Avançada), o Início mostra "Desligado" com o motivo e o atalho para religar. Registra evento (RN-46).
- **RN-33 Reinício e atualização.** Após reiniciar o aparelho ou atualizar o BrainRotBlocker, o sistema religa o serviço de Acessibilidade sozinho; configuração, consumo, pausa, tentativas de senha e espera de senha esquecida são lidos do armazenamento e continuam de onde estavam. A VPN (se escolhida) religa no boot (`BOOT_COMPLETED`), salvo se o sistema a gerencia como "sempre ativa".

### 5.3 Senha de controle
- **RN-40 Criação.** Opcional. Mínimo de 10 caracteres, com pelo menos uma letra, uma letra maiúscula, um número e um caractere especial (nem letra, nem dígito, nem espaço), digitada duas vezes iguais. Guardada como PBKDF2 (`PBKDF2WithHmacSHA256`), sal aleatório de 16 bytes, 120.000 iterações **[medir no aparelho mais fraco; reduzir se > 1 s]**. Nunca em texto puro, nunca em log.
- **RN-41 O que exige senha.** Com senha definida, sem ela só dá para ligar mais bloqueios. Exigem senha: desligar chave, passar o Explorar de "Bloquear tudo" para "Só busca", trocar modo, editar faixas, limite ou dias, aumentar a quantidade de pausas ou ligar "Sem limite" (RN-27), mudar método de sites (exceto escolher um quando está em NENHUM) ou provedor de DNS, desligar a VPN pelo app, desligar o administrador pelo app, trocar ou remover a senha. São livres: escolher um método de sites quando está em NENHUM, ligar uma chave, passar o Explorar de "Só busca" para "Bloquear tudo", ligar a proteção, religar a VPN, pausar (dentro da cota permitida), "Retomar agora", "Cancelar espera" (RN-44), diminuir pausas ou desligar "Sem limite", tema e idioma. Única exceção que desliga sem senha: RN-16.
- **RN-42 Sessão liberada.** Senha correta libera edição por 5 min de TMA ou até o app sair do primeiro plano, o que vier antes. Remover ou trocar a senha sempre pede a senha atual, mesmo com a sessão liberada.
- **RN-43 Tentativas.** As 4 primeiras erradas não têm espera; a 5ª errada gera espera de 1 min; cada erro seguinte dobra a espera (2, 4, 8... até 60 min). Durante a espera o campo fica desabilitado com contagem. Acerto zera. Contador e fim da espera são persistidos e medidos em TMA (reiniciar não zera nem encurta).
- **RN-44 Esqueci a senha.** Inicia uma espera de 48 h de TMA (aparelho ligado). Durante a espera tudo segue bloqueado e a tela mostra o tempo restante e o aviso de que o tempo com o aparelho desligado não conta. Iniciar de novo não reinicia a contagem. Digitar a senha correta cancela. "Cancelar espera" também pode ser tocado sem senha, porque deixa a situação mais restrita (coerente com o `DESIGN.md` 5.7). Ao fim, a senha é removida, a configuração de bloqueio é mantida, e uma notificação avisa.
- **RN-45 Administrador do dispositivo.** Oferecido depois de criar a senha (opcional). Ao pedir para desativar, o sistema mostra o texto de aviso do app ("Desativar permite desinstalar o BrainRotBlocker. Combine isso com quem guarda a senha."). O app não impede a desativação nem a desinstalação: ao desativar (`onDisabled`), notifica que o administrador foi desativado e o app pode ser desinstalado normalmente.
- **RN-46 Histórico para o conhecido.** Lista local no aparelho, vista só com senha, com até 100 eventos (o mais antigo sai): Acessibilidade desligada (início e fim aproximados), admin desativado, ajuste suspeito de hora, DNS Privado desligado, VPN derrubada, navegadores bloqueados (RN-58), app desbloqueado por detecção quebrada (RN-16), espera de senha esquecida iniciada.

### 5.4 Sites
- **RN-50 Método.** Exatamente um: NENHUM, DNS_PRIVADO ou VPN_LOCAL.
- **RN-51 Provedor.** Um provedor do catálogo (2.5.1), com hostname DoT e IPs. Padrão sugerido: CleanBrowsing Adult.
- **RN-52 Verificação do DNS Privado.** Estados: VERIFICADO (`isPrivateDnsActive` e nome do servidor igual ao hostname esperado, sem diferenciar maiúsculas), OUTRO_HOST (nome diferente), AUTOMÁTICO (ativo sem nome), DESLIGADO (inativo), SEM_REDE (sem rede ativa; não conclui). É função pura de `(ativo, nome, esperado, temRede)`. A ativação ou troca do DNS Privado só é persistida após confirmar `VERIFICADO`.
- **RN-53 Vigilância do DNS Privado.** O serviço reavalia RN-52 a cada mudança de rede ou de `LinkProperties` (`onLinkPropertiesChanged`) **[NV]**. Se passou de VERIFICADO para OUTRO_HOST, AUTOMÁTICO ou DESLIGADO, notifica "Bloqueio de sites desligado" com `setTimeoutAfter(60_000)` (cooldown de 1 min). O app não reverte. Com senha definida, vale também a RN-58 (que também notifica ao bloquear navegador, respeitando o cooldown de 1 min).
- **RN-54 DNS Privado não segue horários nem pausa.** Fica sempre ligado; o assistente diz isso.
- **RN-55 VPN local.** Pede consentimento do sistema (`VpnService.prepare`). Roteia só os IPs de DNS fictícios (IPv4 e IPv6). Encaminha consultas por DoT ao provedor, com validação de certificado e SNI. Cache por TTL. Sem resposta em 3 s → SERVFAIL. **Nunca** recorre a DNS sem filtro ou sem criptografia. Domínio da lista pessoal → NXDOMAIN sem consultar o provedor.
- **RN-56 VPN derrubada.** Em `onRevoke` (outra VPN ou o usuário desligou pelo sistema), notifica e mostra no Início. Se o DNS Privado estiver em modo estrito com outro host enquanto a VPN está ativa, conta como filtro contornado: avisa no Início e na tela VPN (mencionando contorno e lentidão), ativa RN-58 com senha e notifica (cooldown/timeout de 1 min), liberando ao voltar o DNS Privado para Automático ou Desligado. Com senha definida, vale também a RN-58.
- **RN-57 Sites sempre bloqueados.** Nem a VPN nem o DNS Privado seguem modo, horários, limite diário ou pausa.
- **RN-58 Navegadores com o filtro desligado por fora.** Ativa quando todas valem: há senha definida; o método é DNS_PRIVADO ou VPN_LOCAL; esse método já funcionou ao menos uma vez desde que foi escolhido (ou desde a última troca de provedor); e agora está desligado ou contornado (DNS: OUTRO_HOST, AUTOMÁTICO ou DESLIGADO; VPN: revogada pelo sistema, parada por fora do app ou contornada por DNS Privado estrito). SEM_REDE não muda o estado anterior. Enquanto ativa, abrir um navegador (RN-59) → `GLOBAL_ACTION_HOME` + mensagem (RN-15) + notificação respeitando o cooldown de 1 min. Termina quando o filtro volta (VERIFICADO ou VPN ligada sem conflito), o método é mudado com a senha, a VPN é desligada pelo app com a senha (e não conta como desligada até ser religada) ou a senha é removida. As telas do sistema nunca são bloqueadas, para dar para religar. Depende da Acessibilidade ligada. Sem senha: só o aviso (RN-53, RN-56).
- **RN-59 O que é navegador.** Pacote que responde a `ACTION_VIEW` com `CATEGORY_BROWSABLE` para um endereço web genérico (`http` e `https` de um host que nenhum app reivindica, ex.: `example.com`), consultado no `PackageManager` com `MATCH_ALL`, excluído o próprio BrainRotBlocker. Não há lista fixa de nomes. A lista é recalculada quando a RN-58 se ativa e quando um pacote é instalado ou reativado com ela ativa. App que só abre links do próprio domínio não é navegador. Abas personalizadas (Custom Tabs) rodam no navegador e contam; páginas em `WebView` dentro de outros apps não contam. **[NV — conferir no aparelho]**

### 5.5 Geral
- **RN-60 Idioma.** Idioma do aparelho começando com `pt` → pt-BR; qualquer outro → inglês.
  No Android 13+, o app oferece o item "Idioma", que abre a configuração de idioma por app do sistema; em versões anteriores o item não aparece.
- **RN-61 Tema.** Escolha no app: Sistema (padrão), Claro ou Escuro. Somente retrato.
- **RN-62 Recusa da divulgação.** "Recusar" não abre a Acessibilidade; o primeiro uso continua, o Início mostra o bloqueio de apps como inativo e o app continua oferecendo Sites e Senha.
- **RN-63 Status.** O Início lista, nesta ordem, os problemas presentes: Acessibilidade desligada; detecção possivelmente quebrada; DNS não VERIFICADO, VPN derrubada ou VPN contornada por DNS Privado estrito (indicando "navegadores bloqueados" quando a RN-58 está ativa); otimização de bateria ativa (com atalho para a tela do sistema). Sem problemas: "Protegido".

---

## 6. Dados, permissões, arquitetura e dependências

### 6.1 Modelo de dados (commonMain, classes imutáveis)
```
Recurso = YT_SHORTS | YT_APP | IG_REELS | IG_EXPLORAR | IG_PARA_VOCE | IG_APP | TIKTOK_APP
ModoExplorar = SO_BUSCA | TUDO
Modo = SEMPRE | HORARIOS | LIMITE_DIARIO
Faixa(inicioMin: Int, fimMin: Int, dias: Set<DiaSemana>)
MetodoSites = NENHUM | DNS_PRIVADO | VPN_LOCAL
ConfigBloqueio(recursos: Set<Recurso>, modoExplorar, modo, faixas: List<Faixa>, limiteMin,
               diasLimite: Set<DiaSemana>, metodoSites, provedorId, listaPessoal: List<String>,
               protecaoLigada, pausas: CotaPausas)       // uma só instância: há um único bloqueio
CotaPausas(porDuracao: Map<Int, Int>, semLimite: Boolean)   // RN-27: minutos → pausas por dia, 0 a 5; padrão 1/1/1
Preferencia(tema: SISTEMA | CLARO | ESCURO)
EstadoSites(jaFuncionou: Boolean, desligadoPorFora: Boolean, avisoTma: Long?)   // avisoTma: último aviso da RN-53 (no máximo um por hora)
Evento(tipo, quandoEpochMs)          // histórico, máximo 100 (RN-46)
EstadoTempo(tma, ultimoElapsed, bootCount, pausaAteTma?, pausasHoje, pausasPorDuracao: Map<Int, Int>, diaPausas,
            consumoDia (data local), consumoMs, ultimoZeramentoTma, suspeitoAteTma?)
EstadoSenha(hash?, sal?, iteracoes, algoritmo, errosSeguidos, esperaAteTma?, esqueciInicioTma?, liberadoAteTma?)
SaudeDeteccao(por pacote: versionCode, tmaUltimaTelaReconhecida, tmaSemReconhecer, sessoesSemReconhecer, avisado)
NoTela(pacote, classe, viewId?, texto?, descricao?, selecionado, rolavel, filhos: List<NoTela>)
Tela = YT_SHORTS_PLAYER | YT_SEGURA | IG_REELS_ABA | IG_REELS_VISUALIZADOR
     | IG_EXPLORAR_GRADE | IG_EXPLORAR_BUSCA | IG_FEED_PARA_VOCE | IG_SEGURA | TIKTOK | DESCONHECIDA
Alvo = Recurso | NAVEGADOR          // o que a mensagem (RN-15) nomeia
Acao = NENHUMA | VOLTAR(alvo) | INICIO(alvo) | CLICAR(no, alvo)
```

### 6.2 Persistência
- `SharedPreferences` privadas do app (já no Android, sem dependência). Cada campo em uma chave; faixas e lista pessoal serializadas por funções puras em `commonMain` (formato texto simples, com teste de ida e volta).
- `android:allowBackup="false"`.
- `android:dataExtractionRules` exclui as preferências do backup e da transferência entre aparelhos (Android 12+).
- Sem banco de dados.

### 6.3 Permissões e componentes (androidApp)
| Item | Por quê |
|---|---|
| Serviço com `BIND_ACCESSIBILITY_SERVICE` | Detecção e ação |
| Serviço com `BIND_VPN_SERVICE` | VPN local de DNS |
| Receiver com `BIND_DEVICE_ADMIN` | Atrito para desinstalar |
| `INTERNET` | DoT no modo VPN |
| `ACCESS_NETWORK_STATE` | Verificar DNS Privado e mudanças de rede |
| `RECEIVE_BOOT_COMPLETED` | Religar a VPN e registrar o boot no TMA |
| `POST_NOTIFICATIONS` (13+) | Avisos de RN-13, RN-44, RN-53, RN-56 |
| `FOREGROUND_SERVICE` (+ tipo exigido pela VPN no 14+) | Notificação contínua da VPN **[NV qual tipo]** |
| `KILL_BACKGROUND_PROCESSES` | Encerrar o processo de fundo do app bloqueado inteiro no Android 9 a 13 (RN-07) |
| `<queries>` com os pacotes de RN-01 | Saber se estão instalados e ler `versionCode` |
| `<queries>` com o intent web genérico (`VIEW` + `BROWSABLE`, `http`/`https`) | Reconhecer navegadores (RN-59) sem `QUERY_ALL_PACKAGES` |
| `localeConfig` (pt-BR, en) | Idioma por app no Android 13+ (RN-60) |

### 6.4 Arquitetura
**`shared/commonMain`** (puro, testado em `testAndroidHostTest`):
- `deteccao/`: `NoTela`, `Tela`, assinaturas por app (dados), `classificar(raiz): Tela`, máquina de estados de um vídeo por vez, `SaudeDeteccao`.
- `regras/`: `ConfigBloqueio`, `faixaVale(...)`, `dataLocal(epoch, offset)` (aritmética própria, sem biblioteca de datas), `atualizarTma`, `registrarConsumo`, `decidir(config, estadoTempo, estadoSites, temSenha, pacote, navegadores, tela, agora): Acao`, regras de senha (tentativas, esperas, esqueci) sem a criptografia, contagem de itens.
- `sites/`: catálogo de provedores, `estadoDnsPrivado(...)`, parser de pacote DNS e montagem de resposta NXDOMAIN/SERVFAIL (puro, sobre `ByteArray`), cache por TTL.
- `shared/androidMain`: `SenhaHasher` (`SecretKeyFactory`, só `javax.crypto` e `java.*`, sem `android.*`), testado em `testAndroidHostTest`.
- `ui/`: telas Compose, estado e ViewModel. Recebe do Android uma interface pequena `Sistema` (abrir telas de configuração, estado do serviço, verificar DNS, hash de senha, ligar VPN), implementada em `androidApp`.
- Strings em `composeResources/values/strings.xml` (inglês, padrão) e `composeResources/values-pt/strings.xml` (pt-BR), para valer a RN-60: idioma `pt*` usa pt-BR; qualquer outro cai no inglês.

**`androidApp`** (casca fina):
- `BloqueioAccessibilityService`: converte `AccessibilityNodeInfo` → `NoTela`, chama `classificar`/`decidir`, executa a `Acao`, mostra a mensagem `TYPE_ACCESSIBILITY_OVERLAY`, amostra o tempo, escuta mudança de hora, fuso, tela e rede.
- `DnsVpnService`: interface TUN, laço de pacotes, socket DoT protegido (`protect()`), usando as funções puras de `sites/`.
- `AdminReceiver`, `BootReceiver`, `Preferencias` (SharedPreferences).
- Testes de instrumentação só onde não há alternativa.

### 6.5 Dependências novas
**Nenhuma proposta.** Alternativas avaliadas e recusadas: DataStore (SharedPreferences basta), kotlinx-datetime (aritmética de data com offset é pequena e testável), kotlinx-serialization (poucos campos), biblioteca de navegação (estado simples), biblioteca de DNS (o parser necessário é pequeno). Se a Etapa 10 mostrar que o parser DNS ou o TLS ficaram grandes demais, a inclusão de uma biblioteca volta como pedido de aprovação.

---

## 7. Etapas de desenvolvimento

Cada etapa: TDD (`CLAUDE.md`), testes citando os `RN`, roteiro manual no aparelho e o gate:

```powershell
.\gradlew.bat :androidApp:assembleDebug :shared:testAndroidHostTest --console=plain
```

Fixtures de árvore ficam em `shared/src/androidHostTest/resources/fixtures/<app>/<versao>/<tela>.xml` (formato do `uiautomator dump`) e são convertidas em `NoTela` no teste com o parser XML da JVM (sem dependência).

Ordem: do mais simples ao mais difícil, respeitando as dependências. O risco assumido é descobrir tarde se a RN-09 é viável; por isso a Etapa 0 já testa a troca de vídeo no aparelho. Detalhamento de cada etapa em `memoria/etapas.md`.

| # | Etapa | Entrega | Testes automatizados | Roteiro manual |
|---|---|---|---|---|
| 0 | **Leituras e sonda** (sem código) | Texto do anúncio de política 18100766; situação do Android 17/Proteção Avançada; `uiautomator dump` do visualizador do Instagram antes e depois de passar de vídeo | — | — |
| 1 | **App inteiro** (TikTok, YouTube, Instagram) | `android-minSdk` 28, serviço de Acessibilidade mínimo, ida à tela inicial (RN-07), mensagem (RN-15) | RN-01, RN-07, RN-15 | Abrir TikTok e TikTok Lite; encerramento do processo no Android 9 a 13 |
| 2 | **Shorts do YouTube** | `NoTela`, classificador `YT_SHORTS_PLAYER`/`YT_SEGURA`, ação RN-06, exportação de árvore no build debug | Fixtures reais (aba, feed, link, início, vídeo comum); RN-05, RN-06, RN-12, RN-14 | Shorts pela aba, feed, busca e link do WhatsApp; vídeo longo continua tocando |
| 3 | **Aba Reels** | Classificador do Instagram, saída da aba (RN-08) | Fixtures da aba Reels e de telas seguras | Entrar na aba Reels; usar Direct, perfis e stories |
| 4 | **Um vídeo por vez** | Máquina de estados do visualizador (RN-09) | Primeiro item liberado; troca de item volta; abrir outro libera de novo | Abrir Reel pelo Direct, Explorar, perfil e feed; tentar passar |
| 5 | **Explorar e "Para você"** | RN-10 (dois modos) e RN-11 | Grade em cada modo; busca liberada; voltar da busca sai; "Seguindo" | Buscar um amigo no modo "Só busca"; "Bloquear tudo"; feed inicial |
| 6 | **Tempo e decisão** | Modos, faixas, limite, pausa, TMA, ajuste suspeito, detecção quebrada | RN-20 a RN-31, RN-13, RN-16 | Configuração fixa no build debug; mudar hora e fuso; reiniciar no meio da pausa |
| 7 | **Persistência e telas** | Permissões, divulgação, passo 1, passo 2, Início, tema, idioma | RN-02 a RN-04, RN-32, RN-33, RN-60 a RN-63 | Primeiro uso completo em pt e en, claro e escuro; recusar a divulgação |
| 8 | **Senha, administrador e histórico** | Senha, administrador do dispositivo, histórico | RN-40 a RN-46 | Errar 6 vezes e reiniciar; "Esqueci"; desinstalar com admin ativo; "Limpar dados" |
| 9 | **DNS Privado e navegadores** | DNS Privado guiado e verificado, navegadores com o filtro desligado | RN-50 a RN-54, RN-58, RN-59 | CleanBrowsing; site adulto e de teste de malware; desligar o DNS; Chrome com "DNS seguro" |
| 10 | **VPN local de DNS** | VPN só de DNS com DoT | RN-55 a RN-57 | Android 9 e recente; tempo de carga de 10 sites; outra VPN; app de banco; reiniciar |

---

## 8. Matriz de testes por regra

"Host" = teste automatizado em `testAndroidHostTest`. "Manual" = roteiro no aparelho. Etapa entre parênteses.

| RN | Casos automatizados (host) | Manual |
|---|---|---|
| RN-01 | catálogo contém os 5 pacotes; TikTok e Lite mapeiam para o mesmo cartão (1) | — |
| RN-02 | app instalado vem com os padrões (Shorts, Reels, TikTok inteiro); TikTok não instalado vem marcado; YouTube e Instagram não instalados vêm desligados e podem ser ligados (7) | Aparelho sem TikTok; instalar depois e abrir |
| RN-03 | 0 itens desabilita botão; "app inteiro" conta 1; modo do Explorar não conta (7) | Conferir rodapé |
| RN-04 | ligar/desligar app inteiro preserva escolhas anteriores (7) | — |
| RN-05 | fixtures de Short por aba, feed, busca, link → VOLTAR; vídeo comum → NENHUMA; fora de vigência → NENHUMA (2/6) | Etapa 2 |
| RN-06 | 3ª classificação em 1,5 s → INICIO; ações a < 400 ms descartadas (2) | Short por link externo |
| RN-07 | app inteiro em primeiro plano → INICIO; encerra processo com API 28 e 33, não com 34; RN-06 e RN-58 não encerram (1/2/9) | TikTok no Android 9 a 13 (conferir que o processo caiu) e no 14+ |
| RN-08 | aba Reels → VOLTAR; Reels desligado → NENHUMA (3) | Etapa 3 |
| RN-09 | visualizador vindo de fora da aba libera o item 1; troca de item → VOLTAR; abrir outro libera de novo; Reels desligado → NENHUMA (4) | Etapa 4 |
| RN-10 | Só busca: grade → CLICAR no campo de busca; sem o campo ou volta da busca → VOLTAR; busca com texto → NENHUMA; Bloquear tudo → VOLTAR; chave desligada → NENHUMA (5) | Etapa 5 |
| RN-11 | feed inicial → CLICAR no logo; menu com "Seguindo" → CLICAR; menu sem a opção → VOLTAR; já em "Seguindo" ou sem o logo → NENHUMA; chave desligada → NENHUMA (5) | Etapa 5 |
| RN-12 | árvore de 2.000 nós < 20 ms; filtro de pacotes segue a config e inclui navegadores só com a RN-58 ativa (1/2/9) | Bateria em 1 dia de uso |
| RN-13 | 3 min em 2 sessões sem tela conhecida após troca de versão → marca; tela reconhecida desmarca; uma notificação por versão (6) | Simular com fixture alterada no build debug |
| RN-14 | release: exportação desabilitada (verificação de flag) (2) | Logcat limpo em release |
| RN-15 | cada `Alvo` gera o texto certo, em pt e en (1/2/9) | Mensagem pequena embaixo, sem bloquear toques |
| RN-16 | app marcado como quebrado: desbloqueia sem senha só as chaves dele; app não marcado não tem a oferta, inclusive com bloqueio errado repetido (6/8) | Simular com fixture alterada no build debug |
| RN-20/28 | tabela verdade de `decidir` com modo × pausa × proteção (6) | — |
| RN-21 | 22:00–02:00 sex: sex 23:00 sim, sáb 01:59 sim, sáb 02:00 não, sex 21:59 não, sáb 23:00 não (se sáb não marcado); início==fim rejeitado; fronteira exata do início vale (6) | Faixa que cruza a meia-noite |
| RN-22 | offset −180 e +60 para o mesmo epoch dão resultados diferentes e corretos (6) | — |
| RN-23/24 | 5 e 240 aceitos; 4 e 245 rejeitados; consumo = limite → bloqueia; limite − 1 ms → libera; dia não marcado → libera; nenhum dia rejeitado; aviso de 1 min em tela e notificação saem uma vez, em pt e en (6/11) | Limite de 5 min |
| RN-25 | amostras de 5 s somam; intervalo de 31 s não conta; tela desligada não conta (6) | Assistir até o limite |
| RN-26 | sessão 23:58–00:03 → 2 min no dia 1, 3 min no dia 2; limite esgotado às 23:50 libera às 00:00 (6) | Virada com o app aberto |
| RN-27 | pausa de 15 min sobrevive a reboot com TMA; Retomar encerra; pausa além da quantidade da duração negada e o dia seguinte libera; todas em 0 negam; "Sem limite" não nega; mudar a configuração não zera o usado; teto de 5 por duração; sem a chave nova vale 1/1/1; aumentar ou ligar "Sem limite" exige senha e diminuir não; não consome o limite; pausar dentro da cota permitida não exige senha; aviso de 1 min restante em tela e notificação uma vez por pausa (6/8/11) | Reiniciar durante a pausa; configurar pausas em Ajustes |
| RN-29 | TMA soma dentro do mesmo boot; boot novo soma só o elapsed; elapsed menor sem boot novo não subtrai (6) | — |
| RN-30 | hora manual +3 h marca suspeito e não zera o limite; com hora automática não marca; após 24 h de TMA desmarca; com senha, HORÁRIOS vira SEMPRE (6) | Adiantar a hora para fugir do horário |
| RN-31 | data local volta um dia → consumo não zera (6) | Mudar fuso para oeste |
| RN-32 | estado "Desligado" quando o serviço não está ligado (7) | Desligar a Acessibilidade |
| RN-33 | estado restaurado das preferências é igual ao salvo (7) | Reiniciar; atualizar o APK por cima |
| RN-40 | 9 caracteres rejeitado e 10 aceito; falta de maiúscula, número ou especial rejeitada (cada uma); confirmação diferente rejeitada; hash ≠ senha; mesma senha com sal diferente gera hash diferente (8) | Tempo de criação no aparelho mais fraco |
| RN-41 | ligar chave, Explorar para "Bloquear tudo", ligar proteção, religar VPN, pausar dentro da cota e Retomar sem senha; desligar chave, Explorar para "Só busca", trocar modo, dias e DNS exigem; aumentar pausas ou ligar "Sem limite" exigem e diminuir não (8/11) | Etapa 8 e 11 |
| RN-42 | 5 min de TMA expira; sair do app expira; trocar ou remover a senha pede a senha mesmo com a sessão liberada; sair do app fecha a tela da senha (8) | — |
| RN-43 | erros 1–4 sem espera; 5º → 1 min; 6º → 2 min; teto 60 min; acerto zera; reboot preserva (8) | Errar 6 vezes e reiniciar |
| RN-44 | 48 h de TMA remove a senha e mantém a config; reiniciar o pedido não reinicia a contagem; senha correta cancela (8) | Conferir contagem |
| RN-45 | `onDisabled` notifica que o administrador foi desativado (11) | Tentar desinstalar com admin ativo; desativar e desinstalar |
| RN-46 | máximo de 100 eventos, mais antigo sai; histórico só abre com senha (8) | — |
| RN-50 | um método por vez; trocar exige senha quando definida (9) | — |
| RN-51 | todo provedor tem hostname e IPs válidos (9) | — |
| RN-52 | cada estado a partir das entradas; comparação sem caixa; troca só persiste após `VERIFICADO` (9/11) | Etapa 9 e 11 |
| RN-53 | VERIFICADO → DESLIGADO notifica com timeout de 1 min; duas mudanças em 1 min notificam uma vez (9/11) | Desligar o DNS Privado |
| RN-55 | consulta da lista pessoal → NXDOMAIN; timeout → SERVFAIL; resposta do cache dentro do TTL; nunca há caminho para DNS em texto aberto (10) | Etapa 10 |
| RN-56 | onRevoke gera aviso; DNS Privado estrito com VPN ativa gera conflito (10/11) | Ligar outra VPN; DNS estrito com VPN ativa |
| RN-54/57 | horários, limite e pausa não mudam o estado dos sites (6/9/10) | Pausar e abrir um site bloqueado |
| RN-58 | com senha e filtro que já funcionou, desligado ou contornado por DNS estrito → navegador vai a INICIO + notifica (cooldown 1 min); sem senha, método NENHUM, nunca funcionou ou SEM_REDE inicial → NENHUMA; outro app → NENHUMA; religado, DNS voltou a Automático/Desligado, VPN desligada pelo app com senha, senha removida → NENHUMA; fora do horário e durante a pausa continua valendo (9/10/11) | Desligar o DNS Privado e a VPN, testar conflito DNS estrito, abrir navegador, religar |
| RN-59 | `decidir` usa só o conjunto recebido; o próprio app nunca está nele (9) | Conferir os navegadores instalados e que app que não é navegador fica liberado |
| RN-60 | `pt-PT`, `pt-BR` → pt-BR; `es`, `en` → en (7) | Trocar idioma do aparelho |
| RN-61/62/63 | tema padrão Sistema e escolha persistida; ordem dos problemas no status (incluindo conflito DNS estrito); recusa mantém Sites disponível (7/11) | Etapa 7 e 11 |

---

## 9. Pontos em aberto

### 9.1 Propostas aprovadas em 2026-12-09
| # | Assunto | Texto aplicado |
|---|---|---|
| D-09 | App não instalado | Chaves utilizáveis para valer quando instalar; desligadas por padrão, menos o TikTok, que vem marcado (RN-02) |
| D-11 | Ordem do primeiro uso | Boas-vindas, permissões, pronto, o que, quando, sites, senha (4.1) |

### 9.2 Decisões que faltam
| # | Pergunta | Como está no texto |
|---|---|---|
| A-03 | O desbloqueio por detecção quebrada (RN-16) volta sozinho (nova versão do app-alvo ou do BrainRotBlocker) ou só quando o usuário ligar? | Só quando o usuário ligar |
| A-10 | Texto do aviso de 1 min restante do limite diário (RN-24) | "Falta 1 minuto do seu limite de hoje" / "1 minute left of today's limit" |

### 9.3 Riscos e provas pendentes
- Etapa 0: ler o anúncio de política 18100766 e confirmar a situação do Android 17 com Proteção Avançada.
- Viabilidade de RN-09 (um vídeo por vez), RN-10 (Explorar) e RN-11 (Para você): sonda da RN-09 na Etapa 0; decisão final nas Etapas 4 e 5.
- RN-58/RN-59: navegadores dentro de apps escapam; abas personalizadas usadas em logins são bloqueadas; se o servidor DNS cair e a pessoa desligar o filtro, os navegadores ficam bloqueados até religar ou até a espera de 48 h; outra VPN (ex.: do trabalho) no lugar da nossa bloqueia os navegadores; conferir que a tela de login de Wi-Fi do sistema não é tratada como navegador **[NV]**.
- RN-07 no Android 9 a 13: `killBackgroundProcesses` só vale depois que o app saiu do primeiro plano, e o app pode religar o próprio processo **[NV — provar na Etapa 1]**.
- "App inteiro" do YouTube: ao ir para a tela inicial, o vídeo pode continuar em miniatura (picture-in-picture) **[NV]**.

---

## 10. Fontes consultadas (2026-12-09)
- Play — Acessibilidade: https://support.google.com/googleplay/android-developer/answer/10964491 ; permissões e VPN: https://support.google.com/googleplay/android-developer/answer/16558241 , https://support.google.com/googleplay/android-developer/answer/12564964 ; anúncio `isAccessibilityTool` (não lido): https://support.google.com/googleplay/android-developer/answer/18100766
- AOSP (espelho, `main`): `core/res/AndroidManifest.xml` (WRITE_SECURE_SETTINGS) e `core/java/android/provider/Settings.java` (PRIVATE_DNS_*), github.com/aosp-mirror/platform_frameworks_base
- `DevicePolicyManager.setGlobalPrivateDnsModeSpecifiedHost`: https://developer.android.com/reference/kotlin/android/app/admin/DevicePolicyManager
- `LinkProperties`: https://developer.android.com/reference/android/net/LinkProperties ; `VpnService`: https://developer.android.com/reference/android/net/VpnService ; Device admin: https://developer.android.com/work/device-admin
- Chrome DNS seguro: https://support.google.com/chrome/answer/10468685
- DNS: https://cleanbrowsing.org/filters/ , https://cleanbrowsing.org/privacy , https://developers.cloudflare.com/1.1.1.1/setup/ , https://developers.cloudflare.com/1.1.1.1/privacy/public-dns-resolver/ , https://adguard-dns.io/en/public-dns.html , https://www.quad9.net/service/service-addresses-and-features , https://nextdns.io/pricing , https://controld.com/free-dns , https://mullvad.net/en/help/dns-over-https-and-dns-over-tls
- ShortStop (`com.ladeon.shortstop`, Missyl): https://shortstop.app , espelho de dados da Play https://appgoblin.info/apps/com.ladeon.shortstop — bloqueio seletivo de vídeo curto, limite diário compartilhado, sessões agendadas, bloqueio de app inteiro, grátis com compras e anúncios, Acessibilidade "só para detectar feeds". Reels em mensagens, senha e trava de desinstalação **não** aparecem na descrição pública.
- Detecção: https://github.com/atick-faisal/Shorts-Blocker , https://github.com/caasion/FeedLock , https://dev.to/vishal_pathak_209/i-reverse-engineered-youtube-to-delete-just-the-shorts-here-is-the-code-3b84
- Android 17 / Proteção Avançada (imprensa, não oficial): https://thehackernews.com/2026/03/android-17-blocks-non-accessibility.html

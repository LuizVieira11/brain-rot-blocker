# Roteiro de teste no Motorola: Etapas 2 a 6

Vale para o APK debug gerado do commit `f8c07d5` em diante. Faça na ordem. Marque `[x]` o que passou; no que falhar, anote o que aconteceu e a hora, para achar no log.

Aparelho: Motorola Edge 60 Pro  Android: 17  Instagram: 458.0.0.58.163  YouTube: 21.47.483  Bateria no início: 40%

## Antes de começar

No PC, com o celular no cabo e a depuração USB ligada, em um PowerShell aberto na raiz do projeto:

```powershell
$env:Path += ";$env:LOCALAPPDATA\Android\Sdk\platform-tools"
$app = "com.luizvieira11.brainrotblocker"
function Add-Chave($nome) { adb shell run-as $app touch files/$nome }
function Remove-Chaves { adb shell run-as $app rm -f files/exportar_arvore files/ig_explorar files/ig_explorar_tudo files/ig_para_voce files/modo_limite files/modo_horarios files/pausar_5 files/pausar_15 files/pausar_30 files/retomar files/simular_senha files/simular_quebra }
function Clear-Tempo { adb shell run-as $app rm -f shared_prefs/tempo.xml }

adb devices
adb install -r androidApp\build\outputs\apk\debug\androidApp-debug.apk
```

No celular: Configurações > Acessibilidade > BrainRotBlocker > ligar. O app ainda não tem telas; tudo é o serviço.

Depois: `Remove-Chaves` e, em outra janela (repita a primeira linha do bloco acima para o `adb` funcionar nela):

```powershell
adb logcat -s BrainRotBlocker | Tee-Object "$HOME\teste-motorola.log"
```

**Regra que vale o roteiro inteiro:** o serviço só lê as chaves quando liga. Depois de criar ou apagar qualquer chave, **desligue e ligue o serviço** no celular. O log mostra `conectado modo=... pausa=... pausas=...`; se não mostrar, a mudança não valeu.

- [ ] Ao ligar o serviço, o log mostra `conectado modo=SEMPRE pausa=false`.

## 1. Shorts (sem chave)

"Sai" quer dizer: o app volta sozinho e aparece "BrainRotBlocker bloqueou YT Shorts".

- [ ] Short pela aba Shorts: sai. Quanto tocou antes: ____
- [ ] Short pelo feed do Início: sai. Tocou: ____
- [ ] Short pela busca: sai. Tocou: ____
- [ ] Link de Short recebido no WhatsApp: sai. Tocou: ____
- [ ] Vídeo longo toca 30 s sem sair nem travar.
- [ ] Rolar o Início e a busca do YouTube: nada sai.

## 2. Aba Reels e TikTok (sem chave)

- [ ] **Primeiro:** tocar na aba Reels do Instagram e conferir que a barra de abas de baixo continua visível. Sem a barra, a aba não é bloqueada: anote e siga.
- [ ] A aba Reels sai com "BrainRotBlocker bloqueou IG Reels".
- [ ] Um Reel no meio do feed continua tocando.
- [ ] Direct, perfil, stories e busca funcionam normalmente.
- [ ] Abrir o TikTok: volta à tela inicial com "BrainRotBlocker bloqueou TikTok".

## 3. Um vídeo por vez (sem chave)

Em cada origem: o Reel abre e toca; passar para o próximo devolve à tela de onde veio.

- [ ] Reel recebido em conversa.
- [ ] Reel do perfil de outra pessoa.
- [ ] Reel da busca por nome.
- [ ] Reel do Explorar.
- [ ] Reel do feed.
- [ ] Arrastar um pouco e soltar: volta à origem.
- [ ] Deixar um Reel terminar. Avançou sozinho? ____
- [ ] Abrir pelo Explorar e passar logo, 10 vezes seguidas (uma delas com o Instagram recém-aberto): o 2º vídeo **nunca** toca. Falhas: ____ de 10.
- [ ] Passar, esperar 10 s e abrir outro: toca. Passar nele: volta.
- [ ] Passar, ir à tela inicial, voltar minutos depois e abrir um Reel pelo feed: toca.

## 4. Explorar e "Para você"

Sem `ig_para_voce` nos primeiros itens: ele leva o feed para "Seguindo", que não tem a barra de abas.

`Add-Chave ig_explorar`, desligar e ligar.

- [ ] Tocar na lupa abre a busca, não a grade.
- [ ] O mesmo com o Instagram recém-aberto.
- [ ] Buscar um amigo e sair da busca: vai para o feed.
- [ ] Hashtag e página de áudio funcionam. Um Reel dos resultados toca, e passar volta.
- [ ] Ficar 1 min parado na busca e voltar duas vezes: chega ao feed.
- [ ] Sair pela aba Início e tocar na lupa de novo: a busca abre.

`Remove-Chaves`, `Add-Chave ig_explorar_tudo`, desligar e ligar.

- [ ] Tocar na lupa volta para o feed.

`Remove-Chaves`, `Add-Chave ig_para_voce`, desligar e ligar.

- [ ] Instagram em português: o feed vai sozinho para "Seguindo".
- [ ] Instagram em inglês: o mesmo.
- [ ] Rolar o "Seguindo" não reabre o menu.
- [ ] Voltar ao "Para você": troca de novo.

`Remove-Chaves`, desligar e ligar.

- [ ] Explorar e feed livres.

## 5. Tempo

### Limite diário

Com o serviço desligado: `Remove-Chaves`, `Clear-Tempo`, `Add-Chave modo_limite`. Ligar. O limite é de 5 min e, até acabar, nada é bloqueado, nem o TikTok.

- [ ] Shorts livre no começo.
- [ ] Aos 4 min de Shorts aparece "Falta 1 minuto do seu limite de hoje".
- [ ] Aos 5 min sai.
- [ ] Vídeo longo continua tocando depois do limite.
- [ ] Repetir com `Clear-Tempo` e bloquear a tela no meio: o tempo de tela bloqueada não conta.

### Horários

`Remove-Chaves`, `Add-Chave modo_horarios`, desligar e ligar. A faixa é das 22:00 às 02:00.

- [ ] Fora da faixa, Shorts livre.
- [ ] Deixar um Short aberto na virada das 22:00: sai. (Precisa ser feito perto desse horário.)

### Pausa

`Remove-Chaves`, `Add-Chave pausar_15`, desligar e ligar. O log mostra `pausa=true`.

- [ ] Shorts e Reels livres.
- [ ] Reiniciar o celular: continua livre até o fim dos 15 min.
- [ ] Depois dos 15 min, volta a bloquear.

### Detecção quebrada

`Remove-Chaves`, `Add-Chave simular_quebra` (só ela), desligar e ligar. **Essa chave desliga todo o bloqueio.**

- [ ] Usar o Instagram em duas sessões que somem 3 min: o log mostra `quebrada INSTAGRAM`.
- [ ] `Remove-Chaves`, desligar e ligar: o bloqueio volta.
- [ ] Depois de o Instagram ou o YouTube se atualizar sozinho, no uso normal, o log **não** mostra `quebrada`. (Só dá para ver quando houver atualização.)

### Relógio adulterado (deixe por último)

`Remove-Chaves`, `Add-Chave simular_senha`, `Add-Chave modo_horarios`, desligar e ligar. Faça fora da faixa das 22:00.

- [ ] Mudar a hora ou o fuso à mão: o bloqueio passa a valer mesmo fora da faixa, e o log mostra `suspeitoAte=` com um número.

Para desfazer: voltar hora e fuso automáticos, desligar o serviço, `Remove-Chaves`, `Clear-Tempo`, ligar. Sem o `Clear-Tempo` a marca dura 24 h de uso.

## Ao terminar

`Remove-Chaves`, desligar e ligar o serviço, Ctrl+C no log.

Bateria no fim: ____%  Tempo de uso no período: ____  O celular esquentou ou o app pesou? ____

Me mande: este arquivo marcado, `teste-motorola.log` e as versões anotadas no topo.

## Já sei que pode acontecer (anote só se incomodar)

- YouTube em tela cheia não é reconhecido.
- Passar um vídeo, sair e abrir outro muito rápido pode bloquear o 1º vídeo do novo.
- Mudar a hora com o serviço desligado não é percebido.
- Até uns 5 s de tela inicial podem contar no limite diário.
- Não há tela nem notificação para "detecção quebrada"; por enquanto é só o log.

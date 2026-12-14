# Roteiro de teste no Motorola: Etapas 6 a 8

As partes A e B são o que nunca passou no seu aparelho. A parte C repete em versão curta o que você já aprovou em 13/12 (Etapas 2 a 5), porque o serviço mudou. Marque `[x]` o que passou; no que falhar, anote o que aconteceu e a hora.

Data: ________  Aparelho: Motorola Edge 60 Pro (Android 17)  Instagram: ________  YouTube: ________  Bateria no início: ____%

## Antes de começar

No PC, com o celular no cabo e a depuração USB ligada, em um PowerShell aberto na raiz do projeto:

```powershell
$env:Path += ";$env:LOCALAPPDATA\Android\Sdk\platform-tools"
$app = "com.luizvieira11.brainrotblocker"
function Add-Chave($nome) { adb shell run-as $app touch files/$nome }
function Remove-Chaves { adb shell run-as $app rm -f files/exportar_arvore files/simular_quebra }
function Clear-Tempo { adb shell run-as $app rm -f shared_prefs/tempo.xml }

adb devices
adb install -r androidApp\build\outputs\apk\debug\androidApp-debug.apk
```

`Add-Chave`, `Remove-Chaves` e `Clear-Tempo` só existem na janela em que o bloco foi colado. Se o emulador estiver ligado, desligue-o antes, ou o `adb` pede para escolher o aparelho.

Para gravar o log, em outra janela (cole antes a primeira linha do bloco):

```powershell
adb logcat -s BrainRotBlocker | Tee-Object "$HOME\teste-motorola.log"
```

**Depois de instalar, nada é bloqueado até você concluir o primeiro uso no app.** Mudanças feitas nas telas valem na hora. Só as chaves de debug exigem desligar e ligar o serviço de Acessibilidade.

## A. Telas

### Primeiro uso

- [ ] Ao abrir, aparecem as boas-vindas e depois a lista de permissões.
- [ ] Na divulgação da Acessibilidade, as aspas de "Para você", "Seguindo" e "Só busca" aparecem.
- [ ] "Recusar": volta à lista, a linha avisa e "Continuar" funciona.
- [ ] "Aceitar e abrir configurações": liga o serviço, volta e a linha fica como ativa.
- [ ] Notificações: aparece o pedido do sistema. Permitir.
- [ ] "O que bloquear": Shorts, Reels e TikTok já vêm ligados.
- [ ] "O app inteiro" do Instagram trava as outras chaves dele; ao desligar, elas voltam como estavam.
- [ ] Desligar tudo: o botão de avançar fica desabilitado.
- [ ] Passo 2: "Sempre" e "Ativar". A Início mostra "Proteção ativa".

### Início e Ajustes

- [ ] Desligar a Acessibilidade: a Início mostra "Proteção interrompida". Religar.
- [ ] Reiniciar o celular: as escolhas continuam.
- [ ] Ajustes > Tema: Escuro com o celular em modo claro, e o contrário. Os ícones da barra de status continuam visíveis em todas as telas, inclusive ao voltar das configurações do sistema.
- [ ] Ajustes > Tema > Sistema; fechar e abrir o app: a escolha continua.
- [ ] Celular em inglês: o app fica em inglês.
- [ ] Ajustes > Idioma abre o idioma por app. (A linha mostra "Do aparelho" mesmo depois de escolher outro: já anotado.)
- [ ] Fonte do sistema no máximo: nenhum botão cortado, e dá para rolar até o fim.
- [ ] TalkBack na divulgação, em "O que bloquear" e no contador de itens.
- [ ] Girar o celular: o app não gira.

## B. Tempo (Etapa 6)

As escolhas ficam em Início > Editar > passo 2.

### Limite diário

Escolher "Com limite diário", 5 min.

- [ ] A Início mostra "0 de 5 min usados hoje" e os Shorts tocam.
- [ ] Aos 4 min aparece "Falta 1 minuto do seu limite de hoje".
- [ ] Aos 5 min o Short sai, e a Início mostra "Limite de hoje atingido. Libera às 00:00".
- [ ] Vídeo longo continua tocando depois do limite.
- [ ] `Clear-Tempo` (com o serviço desligado), repetir e bloquear a tela no meio: o tempo de tela bloqueada não conta.

### Horários

Escolher "Em horários", todos os dias. Os minutos vão de 5 em 5.

- [ ] Faixa começando no próximo múltiplo de 5 e durando 5 min: a Início mostra "Inativo até HH:MM"; o Short toca, sai quando a faixa começa e volta a tocar quando ela termina.
- [ ] Início igual ao fim mostra "Escolha horários diferentes"; sem nenhum dia, o botão fica desabilitado.
- [ ] Faixa que cruza a meia-noite, só se estiver acordado perto desse horário (no emulador já passou).

### Pausa

Voltar para "Sempre". São 3 pausas por dia.

- [ ] Pausar 5 min: aparece "Pausado · volta às HH:MM" e a notificação com "Retomar"; o Short toca.
- [ ] Não tocar em nada até o fim: a notificação some, o Short volta a sair e a Início sai da pausa.
- [ ] Pausar 30 min e reiniciar o celular: continua livre. A notificação não volta (já anotado). "Retomar agora".
- [ ] Pausar 15 min e "Retomar" pela notificação: o Short volta a sair.
- [ ] Sem pausas: os botões ficam desabilitados com "Você já usou as pausas de hoje".

### Detecção quebrada

`Add-Chave simular_quebra`, desligar e ligar o serviço. **Essa chave desliga todo o bloqueio.**

- [ ] Usar o Instagram em duas sessões que somem 3 min: chega uma notificação, e a Início oferece "Desbloquear o Instagram".
- [ ] Desbloquear: só as chaves do Instagram desligam.
- [ ] `Remove-Chaves`, desligar e ligar, marcar o Instagram de novo: o bloqueio volta.

### Relógio adulterado (deixe por último)

Com uma senha de controle definida e o bloqueio em "Em horários", fora da faixa.

- [ ] Mudar a hora ou o fuso à mão: o bloqueio passa a valer mesmo fora da faixa, e o log mostra `suspeitoAte=` com um número.

Para desfazer: hora e fuso automáticos, desligar o serviço, `Remove-Chaves`, `Clear-Tempo`, ligar.

## C. Repetição curta (opcional)

Bloqueio em "Sempre".

- [ ] Um Short sai com "BrainRotBlocker bloqueou YT Shorts"; um vídeo longo toca.
- [ ] A aba Reels sai; o Direct funciona; o TikTok volta à tela inicial.
- [ ] Um Reel aberto por uma conversa toca, e passar volta à conversa.
- [ ] Com "Explorar" em "Só busca", a lupa abre a busca; em "Bloquear tudo", volta ao feed.
- [ ] Com o Feed "Para você" ligado, o feed vai para "Seguindo".

## D. Senha, administrador e histórico (Etapa 8)

Para anotar o tempo do hash, o log precisa estar gravando. Use uma senha que você não use em outro lugar.

- [ ] Com o autofill do Google ativo, definir, trocar e digitar a senha: nenhuma sugestão, preenchimento ou "Salvar senha".
- [ ] No log, anotar `pbkdf2=____ms` (acima de 1000 ms, avisar).
- [ ] Ligar uma chave salva sem pedir senha; desligar uma chave ou pausar pede a senha.
- [ ] Sair do app e voltar: a próxima mudança pede a senha de novo.
- [ ] Errar 6 vezes: espera de 1 min e depois de 2 min. Reiniciar durante a espera: ela continua.
- [ ] "Esqueci a senha" > "Começar a espera": contagem de 48 h; "Cancelar espera" funciona.
- [ ] Ajustes > Histórico pede a senha e mostra os eventos.
- [ ] Ligar "Dificultar desinstalação" e tocar "Desinstalar" no app info e pelo ícone: não desinstala sem desativar o administrador antes.
- [ ] Com o administrador ativo, anotar se "Limpar dados" e "Forçar parada" ficam desabilitados: ______
- [ ] Desativar o administrador nas Configurações: aparece o aviso sobre quem guarda a senha.
- [ ] TalkBack anuncia a contagem de espera; fonte a 200% e tema escuro sem cortes.
- [ ] Depois de abrir o Histórico com a senha, tocar em "Senha de controle": pede a senha de novo. Home e voltar: está nos Ajustes.
- [ ] "Senha de controle": digitar a senha certa, Confirmar e Home na hora. Ao voltar: está nos Ajustes, e abrir de novo pede a senha.
- [ ] Ajustes > Pausas: diminuir não pede senha; aumentar ou ligar "Sem limite" pede.
- [ ] Folha de pausa: mostra as restantes por duração; usada a de 15, vem selecionada a de 5; tudo em 0 diz que estão desligadas.
- [ ] Reiniciar durante uma pausa: a contagem e o uso do dia continuam.
- [ ] No fim, remover a senha e desativar o administrador.

## E. DNS Privado e navegadores (Etapa 9)

Anote antes o que está em DNS privado nas Configurações, para voltar no fim. Se ficar sem internet, volte o DNS privado para "Automático".

- [ ] Início > Sites > DNS privado > Continuar: o guia abre; copiar o endereço, "Abrir configurações" abre uma tela? Caminho do menu no Motorola: ______
- [ ] "Já configurei, verificar" diz que está protegido, no Wi-Fi e nos dados móveis.
- [ ] No Chrome, um site adulto e um domínio de teste de malware não abrem.
- [ ] Chrome > "DNS seguro" com outro provedor: anotar se o site adulto passa a abrir (contorno conhecido): ______
- [ ] Desligar o DNS privado sem senha: notificação e aviso no Início; o Chrome continua abrindo.
- [ ] Com senha e o DNS já verificado, desligar: o Chrome volta à tela inicial; outros apps abrem normalmente; "Religar" não pede senha.
- [ ] Com os navegadores bloqueados: pausar não libera; um login de app que abre aba do Chrome fica bloqueado; uma página dentro de outro app continua abrindo.
- [ ] Com os navegadores bloqueados, instalar outro navegador pela Play: também é bloqueado.
- [ ] Reiniciar com os navegadores bloqueados: continuam bloqueados.
- [ ] Com os navegadores bloqueados, desativar o Chrome no app info e reativar: o Chrome volta a ser bloqueado.
- [ ] Com senha e o DNS verificado, trocar de provedor em Sites: não chega notificação e o Chrome continua abrindo; depois de colar o endereço novo, "Verificar" confirma no Wi-Fi e nos dados móveis.
- [ ] Entrar num Wi-Fi com tela de login: a tela de login abre.
- [ ] Religar o DNS: o Chrome abre. Em Sites, "Desligado" pede a senha.
- [ ] Telas novas em português, tema claro e fonte a 200% sem cortes; TalkBack lê o botão de copiar.
- [ ] No fim, Sites em "Desligado", remover a senha e voltar o DNS privado ao que era. Bateria gasta em 1 dia: ____

## Ao terminar

`Remove-Chaves`, desligar e ligar o serviço, Ctrl+C no log.

- [ ] Depois, sem cabo, 30 min de Instagram e YouTube. Bateria gasta: ____  Esquentou? ____

Me mande: este arquivo marcado e `teste-motorola.log`.

## Já sei que pode acontecer (anote só se incomodar)

- YouTube em tela cheia não é reconhecido.
- Passar um vídeo, sair e abrir outro muito rápido pode bloquear o 1º vídeo do novo.
- Mudar a hora com o serviço desligado não é percebido.
- Até uns 5 s de tela inicial podem contar no limite diário.
- Com o app em um idioma diferente do aparelho, a mensagem de bloqueio e as notificações podem sair no idioma do aparelho.

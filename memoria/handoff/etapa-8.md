# Etapa 8: aprovada pelo reviewer com teste manual pendente (2026-12-13)

333 testes, 0 falhas. **Não commitada** (commit só quando o usuário pedir). Próximo: teste no Motorola; depois Etapa 9, quando ele pedir.

## Para o usuário decidir (aceitar e registrar em `decisoes.md`, ou mudar)
- "Editar" abre sem senha e pede ao salvar o que afrouxa. A spec 4.2 e o DESIGN 5.2 dizem "Editar pede senha"; a RN-41 sustenta o código.
- Sessão liberada só em memória; a spec 6.1 lista `liberadoAteTma` no `EstadoSenha`.
- Confirmar e apertar Home antes do hash terminar deixa a sessão aberta (até 5 min ou o próximo sair). Fere a RN-42; corrigir pede teste de regressão.
- Oferta do administrador é um diálogo na Início (DESIGN 5.7 não o descreve).
- Textos fora da spec: inglês da RN-45, explicação do administrador, notificação do fim das 48 h, rótulos do histórico.
- Hash em 1276 ms no emulador; decidir depois de medir no Motorola.

## Teste no Motorola
Seção 6 de `testes/roteiro-motorola.md`.

## Não testado
RN-16 à mão, transferência entre aparelhos, gerenciador de senhas de terceiros, "Autofill" por toque longo.

## Observações da revisão, não bloqueantes
- Sessão pode ser liberada se o hash terminar com o app já em segundo plano (exige a senha certa).
- Trocar ou remover com sessão vencida: depois da senha é preciso tocar de novo.
- Linha "Definida" nos Ajustes não atualiza se as 48 h vencem com a tela aberta.
- `SenhaHasher.confere` derruba o app se a senha gravada estiver corrompida.
- Notificação do fim das 48 h depende do serviço vivo; a remoção vale mesmo sem ela.

## Emulador
Sem senha e sem admin. `tempo.xml` ficou com ajuste suspeito (24 h) do teste de relógio.

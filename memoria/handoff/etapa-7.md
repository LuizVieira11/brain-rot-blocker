# Próximo passo: Etapa 8, quando o usuário pedir

Etapa 7 aprovada pelo reviewer (260 testes) e commitada. Em 2026-12-13 o usuário fez o teste físico no Motorola e informou que tudo funcionou. As decisões estão em `decisoes.md`.

## Para o usuário decidir
- Biblioteca de teste de UI do Compose: dois bugs de layout (botões da O3 com fonte a 200%; botão "Editar" desalinhado na Início) foram corrigidos sem teste de regressão. Aprovar a biblioteca ou aceitar a cobertura pelo roteiro.
- Revisar a tradução em inglês da divulgação (vai na declaração da Play) e os textos fora da spec: corpo da notificação da RN-13 e nome do canal ("Avisos" / "Alerts").
- "Ajustes > Idioma" mostra sempre "Do aparelho" (`ui/Ajustes.kt`), como no esboço do DESIGN.

## Observações da revisão, não bloqueantes
- `res/xml/servico_acessibilidade.xml` não declara `android:packageNames`: do bind até `aplicarConfig()` vale todos os pacotes (já era assim). Declarar no XML resolve.
- Ícones escuros na barra de status com fundo escuro: visto uma vez após reboot, sem causa conhecida.
- O ícone do app ainda é o do template.
- Notificações e mensagens do serviço seguem o idioma do sistema.

## Não testado
Na revisão, sem informe específico do usuário depois: fim natural da pausa, pausa atravessando reboot, vídeo longo depois do limite, "Outros apps" sem TikTok, parte das telas no escuro, TalkBack, aparelho em outro idioma, bateria e aquecimento.

## Limites conhecidos
Ver `etapa-6.md`.

## Ambiente
O emulador ficou com `pt-BR` como segundo idioma do sistema (o app Ajustes travou ao remover).

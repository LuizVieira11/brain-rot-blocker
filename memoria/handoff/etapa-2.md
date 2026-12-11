# Próximo passo: Etapa 2 (Shorts do YouTube)

Etapa 1 aprovada pelo reviewer e testada no Motorola (Android 17) em 2026-12-10, commitada. Falta o usuário aprovar a Etapa 2. Perguntar se o fluxo autônomo vale de novo (foi autorizado só para a Etapa 1).

- Pendente da Etapa 1: RN-07 no Android 9 a 13 (emulador API 28 ou 33 com TikTok Lite; `pidof` vazio após o bloqueio).
- Ajustes não bloqueantes em `BloqueioAccessibilityService.kt`: `removerMensagem` zerar a referência antes do `removeView`; aviso do `runCatching`.
- Etapa 7: descrição do serviço ganhar as duas linhas da divulgação que faltam (TikTok só nome do app; um vídeo por vez).

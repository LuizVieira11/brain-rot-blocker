# Políticas e Android 17 (lido em 2026-12-10)

- answer/18100766 (2026-10-29, prazo de 30 dias): esclarece o uso e a divulgação da flag `isAccessibilityTool`. Página truncada na leitura; não se viu exigência nova para apps sem a flag. Reler o texto inteiro antes de publicar.
- answer/10964491: automação determinística ("se X, faça Y") continua permitida; ações autônomas, não.
- Android 17 com Proteção Avançada bloqueia e revoga a Acessibilidade de apps que não são ferramentas de acessibilidade: confirmado só por imprensa, não por fonte oficial do Android.
- Há API oficial para detectar: `AdvancedProtectionManager.isAdvancedProtectionEnabled`, permissão `QUERY_ADVANCED_PROTECTION_MODE` (https://developer.android.com/privacy-and-security/advanced-protection-mode). A permissão não está na spec 6.3: propor junto da RN-32.
- Nada disso inviabiliza o produto.

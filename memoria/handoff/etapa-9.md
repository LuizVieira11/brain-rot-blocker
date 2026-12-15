# Etapa 9 — onde parou (2026-12-13)

Implementada e conferida no emulador (API 37): estados do DNS, avisos, notificação, bloqueio do Chrome com senha, pausa, histórico. Aprovada pelo reviewer com teste manual pendente (396 testes, com as regressões em Robolectric). Commitada em 2026-12-14.

## Próximo passo
Nenhum: em 2026-12-14 o usuário informou que o teste no Motorola passou. Em 2026-12-13 o filtro de sites (adulto e malware) tinha ficado fora por decisão dele; não confirmado se entrou nesse teste.

## Limites conhecidos
- Senha criada depois de o DNS já ter caído não gera o evento "Navegadores bloqueados".
- Sem rede, o Início mantém o último estado.
- Navegador com "DNS seguro" próprio escapa; WebView dentro de outro app fica livre.
- Uma vez, depois de `adb install -r`, a tela ficou branca por mais de 1 min no emulador lento (processo iniciado pelo serviço); não repetiu e a causa não foi apurada.

## Menores, sem correção
- Só debug: com `exportar_arvore` e a RN-58 ativa, a árvore do Chrome é exportada, com a barra de endereço, contrariando a spec 2.6 (o app não a lê). Correção: não incluir navegadores no filtro ao exportar.
- "Verificar" logo após abrir o app a frio pode dizer "Sem conexão"; o Início não atualiza com mudança de rede enquanto aberto (inferido pelo reviewer, não testado).

## Não testado
- Instalar um navegador com a RN-58 ativa (`PACKAGE_ADDED`), reiniciar com ela ativa, expiração das 48 h do "Esqueci a senha" encerrando o bloqueio, português no aparelho, tema claro e fonte 200% nas telas novas.

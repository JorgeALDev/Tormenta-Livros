# Matriz de responsividade Windows

Usar a largura e a altura efetivamente disponíveis à janela, repetindo os testes com escala do Windows em 100%, 125% e 150%.

| Janela | Comportamento esperado |
|---|---|
| 1440 × 900 | Sidebar completa, grade com várias colunas e leitura dividida habilitável. |
| 1366 × 768 | Cartões e menus sem corte; conteúdo rolável. |
| 1280 × 720 | Grade com menos colunas e navegação utilizável. |
| 1180 dp ou mais | Dois leitores podem ser mostrados lado a lado. |
| 1024 × 768 | Sidebar compacta; uma sessão de leitura visível. |
| 800 × 600 | Grade compacta e conteúdo rolável; menu do leitor não ultrapassa a janela. |
| 640 × 480 | Uma sessão visível; abas rolam horizontalmente; ações acessíveis pelo menu. |

## Casos

- Abrir o catálogo em cada tamanho e conferir cabeçalho, busca, filtros, cartões e rolagem.
- Abrir várias sessões; alternar sem reiniciar os navegadores já criados.
- Com duas sessões abertas, testar leitura dividida a partir de 1180 dp; abaixo desse limite, apenas a sessão ativa deve permanecer visível.
- Redimensionar a janela enquanto a divisão está ativa e restaurar a largura; nenhuma aba deve ser fechada.
- Confirmar que os controles de leitura nativos AnyFlip ficam dentro do conteúdo da publicação e continuam operáveis.
- Confirmar que o menu do TLivros não duplica ações internas do livro e não fica cortado.
- Testar menu de favoritos locais e anotações locais em janelas estreitas.
- Ativar modo foco e tela cheia; confirmar que os comandos de saída continuam disponíveis.
- Comparar fluidez no JCEF com Chrome/Edge, registrando uma e duas sessões. Não inferir melhoria de FPS sem medição.

## Critérios de aceitação

- Nenhum texto, cartão, menu ou ação do aplicativo fica cortado ou sobreposto.
- Uma janela estreita não força duas publicações lado a lado.
- Redimensionar a janela não destrói sessões.
- A barra nativa do AnyFlip não é escondida nem substituída pelo TLivros.

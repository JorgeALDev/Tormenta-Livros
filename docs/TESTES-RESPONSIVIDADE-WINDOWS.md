# Matriz de responsividade Windows

Usar a largura e a altura efetivamente disponíveis à janela, repetindo os testes com escala do Windows em 100%, 125% e 150%.

| Janela | Comportamento esperado |
|---|---|
| 1440 × 900 | Sidebar completa ou recolhida manualmente; dois leitores podem ser exibidos. |
| 1366 × 768 | Cartões e menus sem corte; divisão só se cada leitor mantiver a largura mínima. |
| 1280 × 720 | Grade com menos colunas e navegação utilizável; divisão sujeita à área útil. |
| 966 dp de largura e 480 dp de altura | Limite mínimo teórico para dois leitores de 480 dp e divisor de 6 dp. |
| 1024 × 768 | Sidebar completa; divisão possível no limite de largura, com proporção próxima de 50/50. |
| 800 × 600 | Grade compacta e conteúdo rolável; menu do leitor não ultrapassa a janela. |
| 640 × 480 | Uma sessão visível; abas rolam horizontalmente; ações acessíveis pelo menu. |

## Casos

- Abrir o catálogo em cada tamanho e conferir cabeçalho, busca, filtros, cartões e rolagem.
- Abrir várias sessões; alternar sem reiniciar os navegadores já criados.
- Com duas sessões abertas, testar a divisão a partir de 966 dp por 480 dp; abaixo do limite, apenas a sessão ativa deve permanecer visível.
- Arrastar o divisor em larguras grandes e confirmar que nenhum leitor fica abaixo de 35% da largura e que os dois painéis respeitam 480 dp quando a escala permitir.
- Em janelas amplas, recolher e expandir a barra lateral; a preferência deve permanecer durante a navegação entre Biblioteca e Configurações.
- Confirmar que a faixa do leitor tem somente os comandos principais e que os demais ficam em “Mais opções”.
- Redimensionar a janela enquanto a divisão está ativa e restaurar a largura; nenhuma aba deve ser fechada.
- Confirmar que os controles de leitura nativos AnyFlip ficam dentro do conteúdo da publicação e continuam operáveis.
- Confirmar que o menu do TLivros não duplica ações internas do livro e não fica cortado.
- Testar menu de favoritos locais e anotações locais em janelas estreitas.
- Ativar modo foco e tela cheia; confirmar que os comandos de saída continuam disponíveis.
- Comparar fluidez no JCEF com Chrome/Edge, registrando uma e duas sessões. Não inferir melhoria de FPS sem medição.

## Critérios de aceitação

- Nenhum texto, cartão, menu ou ação do aplicativo fica cortado ou sobreposto.
- Uma janela estreita não força duas publicações lado a lado.
- A divisão não reduz qualquer painel abaixo da largura mínima útil.
- Os comandos menos frequentes não se espalham em várias linhas acima do livro.
- Redimensionar a janela não destrói sessões.
- A barra nativa do AnyFlip não é escondida nem substituída pelo TLivros.

# Testes de responsividade — Windows

A interface usa breakpoints em dp (espaço efetivamente disponível), não a resolução física do monitor. O Windows pode reduzir o espaço lógico disponível quando a escala de exibição está em 125% ou 150%.

## Matriz de verificação

| Janela de teste | Cenário | Resultado esperado |
|---|---|---|
| 1920 × 1080 | Desktop amplo | Barra lateral completa, grade com várias colunas e cabeçalho em uma linha. |
| 1366 × 768 | Notebook comum | Cartões sem corte, busca e filtros acessíveis e grade rolável. |
| 1280 × 720 | Janela média | Cartões em menos colunas; busca permanece utilizável; leitor conserva os controles. |
| 1024 × 768 | Janela estreita | Navegação compacta com rótulos, cabeçalho reorganizado e grade adaptada. |
| 800 × 600 | Janela pequena | Uma ou duas colunas, conteúdo sem sobreposição e rolagem da biblioteca. |
| 640 × 480 | Janela muito pequena | Navegação compacta, ações acessíveis, cabeçalho reduzido e grade com rolagem. |

Repetir ao menos os casos 1366 × 768 e 1024 × 768 com escala do Windows em 100%, 125% e 150%. Também testar a maximização/restauração da janela e alternar entre Biblioteca, Leitor e Configurações.

## Critérios de aceitação

- Nenhum texto, botão ou campo deve ficar cortado ou sobreposto.
- Cada livro deve aparecer em um único cartão: capa, título, categoria e ações no mesmo contêiner.
- A capa deve manter a proporção integral (`ContentScale.Fit`).
- Filtros e abas podem rolar horizontalmente quando não couberem.
- Configurações, detalhes e formulários devem rolar verticalmente quando necessário.
- Ao alterar categoria ou busca, a grade volta ao primeiro item.
- O leitor deve preencher a área restante, sem cobrir a barra de controles.

Esta matriz é um roteiro de teste manual. Os tamanhos listados não substituem testes no Windows real com as escalas usadas pelo usuário.

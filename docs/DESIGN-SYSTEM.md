# Sistema visual — Tormenta Livros

O projeto usa uma direção editorial de fantasia: as capas reais dos livros são o principal material visual; o aplicativo organiza o acervo e não compete com as ilustrações.

## Princípios

- Não usar imagens geradas por IA.
- Não usar fundos ilustrados aleatórios nem repetir o logotipo em todos os painéis.
- Preservar a proporção integral das capas: os cartões usam `ContentScale.Fit` para evitar cortes de título, autoria e arte.
- Usar ornamentos com moderação. A interface é uma biblioteca de consulta, então leitura, busca e navegação vêm primeiro.
- Manter todos os elementos funcionais no redimensionamento da janela.

## Paleta

| Função | Escuro | Claro |
|---|---|---|
| Fundo | `#151417` | `#F3EFE8` |
| Superfície | `#211E22` | `#FFFCF7` |
| Superfície elevada | `#302A2F` | `#EAE2D9` |
| Vinho principal | `#9C4654` | `#773642` |
| Vinho selecionado | `#49242D` | `#F0D8DC` |
| Dourado secundário | `#D0AD6B` | `#795922` |
| Texto principal | `#F0EAE4` | `#2A2523` |
| Texto secundário | `#C7BBC0` | `#615852` |

A seleção usa vinho; dourado fica reservado para ênfase, pequenos rótulos e detalhes editoriais. Os pares de texto/fundo principais da paleta foram calculados e ficam acima do mínimo de 4,5:1 para texto normal: marfim/grafite 15,38:1; texto secundário escuro/superfície 8,87:1; texto principal claro/fundo 13,21:1; texto secundário claro/superfície 6,78:1. Isso não substitui a verificação de todos os estados e componentes no aplicativo. Referência de contraste: WCAG 2.2, critério 1.4.3.

## Tipografia

- **Noto Sans**: texto de interface, busca, botões, categorias e metadados.
- **Noto Serif Display**: títulos de página, títulos dos cartões e cabeçalhos de detalhes.
- Os arquivos TTF versionados ficam em `desktop/src/desktopMain/composeResources/files/assets/fonts/`. O Gradle sincroniza automaticamente essa pasta para `desktop/src/desktopMain/resources/assets/` antes de `desktopProcessResources`, disponibilizando as fontes no classpath JVM. A pasta `resources/assets/` é uma cópia gerada e ignorada pelo Git.
- As fontes são distribuídas sob SIL Open Font License 1.1. Consulte `desktop/src/desktopMain/composeResources/files/assets/fonts/OFL-NOTO.txt`.

## Biblioteca e cartões

- O cabeçalho de biblioteca é compacto e não repete a marca que já está na barra lateral. Em janelas com pouca altura, seus espaços verticais também diminuem.
- A busca fica junto ao título da seção; em janelas estreitas passa para uma linha própria.
- Filtros ficam em uma faixa horizontal rolável.
- A grade usa `GridCells.Adaptive`; a quantidade de colunas muda conforme a largura útil. Ao trocar de categoria ou termo de busca, a grade retorna ao início para não deixar a primeira linha parcialmente cortada.
- A largura mínima do cartão se ajusta a três faixas de largura. Os cartões mantêm a proporção da capa, metadados em ordem consistente e ações alinhadas.
- O cartão mostra título, categoria e ações; o catálogo não exibe contagem de páginas.
- A tela de detalhes também mostra a capa, descrição, edição e autoria cadastradas.

## Navegação adaptável

A barra lateral reduz para ícones quando a janela perde largura. A biblioteca reorganiza cabeçalho e busca, preserva filtros roláveis e adapta a grade. Configurações e diálogos longos usam rolagem vertical.

Os pontos de quebra atuais são parâmetros de partida, não garantias para todas as combinações de escala do Windows. O layout usa a largura efetivamente disponível ao aplicativo, não a resolução nominal do monitor. A matriz de testes manuais está em [`TESTES-RESPONSIVIDADE-WINDOWS.md`](TESTES-RESPONSIVIDADE-WINDOWS.md).

## Ícones e ornamentos

Os poucos ícones de navegação são vetores desenhados em Compose Canvas, sem fontes externas de ícones e sem imagens bitmap adicionais. As capas, o emblema e o ícone do aplicativo permanecem arquivos fornecidos pelo proprietário; não são substituídos por arte sintética.

## Referências técnicas

- [Compose Multiplatform — Adaptive layouts](https://kotlinlang.org/docs/multiplatform/compose-adaptive-layouts.html): padrões adaptativos, classes de tamanho, orientação e entrada.
- [Compose Multiplatform — Recursos e fontes](https://kotlinlang.org/docs/multiplatform/compose-multiplatform-resources-usage.html): formatos de fontes suportados e uso de fontes locais.
- [Compose Multiplatform — Distribuições nativas](https://kotlinlang.org/docs/multiplatform/compose-native-distribution.html): recursos JVM empacotados no classpath.
- [Noto Fonts — Licença e uso](https://notofonts.github.io/noto-docs/website/use/): famílias Noto sob OFL.


## Leitor

O leitor utiliza uma barra fina do próprio aplicativo para abas, Biblioteca, modo foco, tela cheia e escolha do segundo livro. Os controles redundantes de voltar, avançar, recarregar e pesquisa interna foram removidos da barra do aplicativo; a navegação de páginas, zoom e miniaturas permanece no AnyFlip.

A área externa do navegador utiliza grafite para harmonizar publicações com modelos diferentes. O HTML interno permanece sob controle do publicador, portanto diferenças de toolbar e fundo podem existir entre livros. O modo foco esconde a barra lateral, mas conserva as abas para trocar de publicação.

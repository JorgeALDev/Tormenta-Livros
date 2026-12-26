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
- Os arquivos TTF versionados ficam em `src/desktop/src/desktopMain/composeResources/files/assets/fonts/`. O Gradle sincroniza automaticamente essa pasta para `src/desktop/src/desktopMain/resources/assets/` antes de `desktopProcessResources`, disponibilizando as fontes no classpath JVM. A pasta `resources/assets/` é uma cópia gerada e ignorada pelo Git.
- As fontes são distribuídas sob SIL Open Font License 1.1. Consulte `src/desktop/src/desktopMain/composeResources/files/assets/fonts/OFL-NOTO.txt`.

## Biblioteca e cartões

- O cabeçalho de biblioteca é compacto e não repete a marca que já está na barra lateral. Em janelas com pouca altura, seus espaços verticais também diminuem.
- A busca fica junto ao título da seção; em janelas estreitas passa para uma linha própria.
- Filtros ficam em uma faixa horizontal rolável.
- A grade usa `GridCells.Adaptive`; a quantidade de colunas muda conforme a largura útil. Ao trocar de categoria ou termo de busca, a grade retorna ao início para não deixar a primeira linha parcialmente cortada.
- A largura mínima do cartão se ajusta ao espaço disponível. Em celulares estreitos, a grade busca duas colunas e usa cartões compactos: tocar na capa ou no cartão abre detalhes; o botão principal abre o livro. Em tablets e desktop, detalhes e abertura permanecem como ações separadas.
- Os cartões mantêm a proporção integral da capa e metadados em ordem consistente; o catálogo não exibe contagem de páginas.
- A tela de detalhes também mostra a capa, descrição, edição e autoria cadastradas.

## Navegação adaptável

A identidade, os destinos e os nomes de navegação permanecem iguais no Android e no desktop. A apresentação muda conforme o espaço disponível e o tipo de interação:

- No Windows, a barra lateral pode ser recolhida manualmente em janelas amplas e vira uma coluna de ícones automaticamente em janelas estreitas.
- No Android compacto, a navegação principal fica na barra inferior; em telas mais largas, usa trilho lateral. A Biblioteca utiliza o próprio cabeçalho editorial e oculta a barra superior redundante, preservando espaço para capas e filtros.
- No leitor, as ações principais ficam em uma faixa curta. Comandos menos frequentes são agrupados em “Mais opções”, evitando que o menu crie várias linhas acima da publicação.
- As abas continuam em uma faixa horizontal rolável; a quantidade de abas não aumenta a altura da barra.

A biblioteca reorganiza cabeçalho e busca, preserva filtros roláveis e adapta a grade. Configurações e diálogos longos usam rolagem vertical.

O layout usa a largura efetivamente disponível ao aplicativo, não a resolução nominal do monitor. Os pontos de quebra continuam sujeitos à validação em escalas diferentes. A matriz de testes manuais está em [`TESTES-RESPONSIVIDADE-WINDOWS.md`](TESTES-RESPONSIVIDADE-WINDOWS.md).

## Leitura dividida

Dois livros só aparecem simultaneamente quando a janela oferece pelo menos 480 dp para cada publicação, mais 6 dp para o divisor, e pelo menos 480 dp de altura. A largura mínima da janela fica, portanto, em 966 dp. Abaixo disso, o segundo livro continua aberto na sessão, mas fica temporariamente fora da área visível; ele reaparece quando a janela volta a comportar dois leitores.

No desktop, o divisor começa em 50/50, respeita o mínimo de largura de cada painel e limita a proporção a 35/65–65/35. No Android, a divisão permitida usa proporção igualitária 50/50 nesta etapa. A implementação não tenta forçar dois leitores em telefones ou janelas médias.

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


## Acabamento visual da etapa 5

- A tipografia agora é definida por `tormentaTypography` em `commonMain`: títulos usam a família editorial serifada e controles/textos usam a família sem serifa. Android utiliza as famílias serif/sans do sistema; Desktop injeta as fontes Noto locais licenciadas.
- A Biblioteca usa o cartão compacto em toda largura útil inferior a 600 dp, evitando botões lado a lado e texto comprimido em telefones de largura intermediária. A grade preserva duas colunas em aparelhos estreitos e continua adaptativa em tablets e Desktop.
- No leitor Android, a barra de comandos reduz os rótulos abaixo de 600 dp, antes de os comandos competirem pelo espaço horizontal. Abas continuam em faixa horizontal rolável.
- Configurações compartilha o mesmo cabeçalho editorial, cartões de seção e estados de controles entre Android e Desktop. A limpeza da sessão preserva o catálogo e as anotações.
- Navegação Android usa superfícies e indicadores selecionados derivados do tema compartilhado.

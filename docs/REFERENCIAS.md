# Referências e fontes

Este projeto utiliza documentação oficial para os dados editoriais e de distribuição. O leitor do Livro Básico Jogo do Ano v1.3 foi localizado no AnyFlip, hospedado por uma conta de terceiro: [AnyFlip — Tormenta20 Edição Jogo do Ano v1.3](https://anyflip.com/jbukt/ljji/basic/). Essa página não é um canal oficial da Jambô. Os endereços integrados no aplicativo usam a rota principal de leitura do host `online.anyflip.com`, sem o segmento `/mobile/`, destinada ao leitor principal no desktop.

- [Catálogo Tormenta20 — Jambô Editora](https://jamboeditora.com.br/produto-tag/tormenta20/): referência dinâmica para títulos e materiais publicados na linha T20.
- [Tormenta20 — Guia de NPCs](https://jamboeditora.com.br/produto/tormenta20-guia-de-npcs/): produto descrito pela editora como suplemento de Tormenta20.
- [Tormenta20 — Bestiário de Arton](https://jamboeditora.com.br/produto/tormenta20-bestiario-de-arton/): página oficial do suplemento digital/físico.
- [Licença Aberta da Jambô](https://jamboeditora.com.br/licenca-aberta/): delimita quais materiais são liberados e reservados. Marcas, logos, símbolos, identidade visual, projetos gráficos e ilustrações são conteúdo reservado.
- [Compose Multiplatform — Native distributions](https://kotlinlang.org/docs/multiplatform/compose-native-distribution.html): configuração de `jpackage`, criação de EXE/MSI, runtime empacotado, ícone, instalação por usuário e atualização via UUID.
- [Oracle JDK — jpackage](https://docs.oracle.com/en/java/javase/21/docs/specs/man/jpackage.html): ferramenta oficial para criar instaladores e pacotes de aplicações Java.

A página comercial da Jambô é dinâmica. O número total de resultados inclui diferentes tipos de materiais, como livros, campanhas, produtos da Iniciativa T20 e acessórios, e não representa uma contagem bibliográfica de livros.

## Interface e tipografia

- [Compose Multiplatform — Adaptive layouts](https://kotlinlang.org/docs/multiplatform/compose-adaptive-layouts.html): recomenda layouts por largura disponível, padrões de lista/detalhe e testes nas quebras de tamanho.
- [Compose Multiplatform — Uso de recursos e fontes](https://kotlinlang.org/docs/multiplatform/compose-multiplatform-resources-usage.html): formatos locais de fonte e uso com Compose.
- [Compose Multiplatform — Distribuições nativas](https://kotlinlang.org/docs/multiplatform/compose-native-distribution.html): carregamento de arquivos JVM incluídos em `src/.../resources`.
- [Noto Fonts — Como usar e licenciamento](https://notofonts.github.io/noto-docs/website/use/): famílias Noto sob SIL Open Font License 1.1.
- [Noto Serif Display — detalhes e licença](https://fontsource.org/fonts/noto-serif-display/about): classificação editorial serifada e licença OFL-1.1.
- [Noto Sans — detalhes e licença](https://fontsource.org/fonts/noto-sans/about): família sem serifa para interface e licença OFL-1.1.

A direção visual está documentada em [`DESIGN-SYSTEM.md`](DESIGN-SYSTEM.md). O projeto não adiciona fundos ou ilustrações geradas por IA. As fontes Noto e elementos vetoriais desenhados no Compose sustentam a interface; imagens locais opcionais não são incluídas no repositório público.

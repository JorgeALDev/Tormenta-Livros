# Correções mínimas para preparar o Git

Copie os dois arquivos deste pacote para a raiz do projeto `TormentaLivros`, substituindo os existentes:

- `.gitignore`
- `README.md`

O `.gitignore` agora exclui também as capas, o logotipo e o ícone no caminho `composeResources`, além do caminho de recursos JVM. As fontes Noto e o arquivo da licença OFL permanecem no projeto.

O README agora descreve o fluxo JDK que foi confirmado no computador do mantenedor: o Gradle pode continuar no JBR do Android Studio, enquanto o Compose Desktop usa o JDK 21 completo localizado para `jpackage`/`jlink`.

Este patch não modifica código Kotlin, catálogo, links, identidade visual ou funcionamento do aplicativo.

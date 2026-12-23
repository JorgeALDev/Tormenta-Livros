# Capas organizadas — Tormenta Livros

As três capas enviadas foram incluídas no projeto e convertidas para PNG verdadeiro.
Os arquivos originais tinham conteúdo WebP, apesar da extensão `.png`.

## Arquivos adicionados

- `guia-de-npcs.png` — Guia de NPCs
- `libertacao-de-valkaria.png` — A Libertação de Valkaria
- `coracao-de-rubi.png` — Coração de Rubi

## Onde os arquivos ficam

As imagens estão nos dois locais:

- `desktop/src/desktopMain/resources/assets/covers/` — recursos JVM carregados pelo aplicativo Windows.
- `desktop/src/desktopMain/composeResources/files/assets/covers/` — pasta de recursos que aparece na estrutura do projeto no IDE.

O `AssetLoader` do aplicativo desktop carrega pelo classpath JVM. A tarefa Gradle `syncDesktopAssets` copia automaticamente as imagens de `composeResources` para os recursos JVM antes de `desktopProcessResources`. O script `COPIAR-RECURSOS.bat` continua disponível para cópia e conferência manual.

## Adicionar outra capa

1. Salve a imagem na pasta `desktop/src/desktopMain/composeResources/files/assets/covers/`.
2. Use uma extensão que corresponda ao conteúdo real do arquivo. Para PNG, o arquivo deve ser PNG verdadeiro; não basta renomear WebP para `.png`.
3. O Gradle sincroniza a nova imagem automaticamente durante a execução/compilação. Para conferir ou copiar manualmente, execute `COPIAR-RECURSOS.bat`.
4. Cadastre o caminho em `coverAsset`, por exemplo `covers/nome-da-capa.png`.

As capas atuais foram verificadas quanto à existência, extensão, formato e leitura da imagem.

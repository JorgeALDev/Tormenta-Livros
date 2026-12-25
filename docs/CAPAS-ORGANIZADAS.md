# Recursos gráficos locais — Tormenta Livros

## Capas de publicações

A pasta `src/desktop/src/desktopMain/composeResources/files/assets/covers/` é a fonte das capas usadas pela Biblioteca. O pacote limpo mantém a pasta, mas não redistribui imagens de capas de livros. Elas podem ser restauradas a partir da cópia de segurança local somente quando você tiver autorização para utilizá-las.

A interface funciona sem capas: quando um arquivo não existe ou não pode ser carregado, o cartão apresenta o substituto textual baseado em `coverLabel`.

## Adicionar ou restaurar uma capa

1. Coloque a imagem autorizada em `src/desktop/src/desktopMain/composeResources/files/assets/covers/`.
2. Use uma extensão que corresponda ao conteúdo real do arquivo. Não basta renomear WebP para `.png`.
3. O Gradle sincroniza os recursos durante a compilação. A cópia JVM em `src/desktop/src/desktopMain/resources/assets/` é gerada automaticamente e não deve ser editada manualmente.
4. Cadastre o caminho em `coverAsset`, por exemplo `covers/nome-da-capa.png`.

## Fontes

O Desktop referencia seis arquivos Noto `.ttf`. Os binários não são redistribuídos neste pacote de reorganização. Copie os arquivos originais da pasta de fontes da cópia de segurança para `src/desktop/src/desktopMain/composeResources/files/assets/fonts/`. O aviso de licença `OFL-NOTO.txt` permanece nesta pasta.

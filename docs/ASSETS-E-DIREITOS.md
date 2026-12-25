# Recursos e direitos

A identidade visual do aplicativo está em `src/desktop/src/desktopMain/composeResources/files/assets/branding/` e `decorations/`.

Os arquivos Noto `.ttf` referenciados pelo Desktop devem ser mantidos localmente em `src/desktop/src/desktopMain/composeResources/files/assets/fonts/`. O pacote de reorganização conserva `OFL-NOTO.txt`, mas não redistribui os binários das fontes. Restaure-os da sua cópia de segurança local antes de executar o Desktop.

As capas das publicações são recursos de terceiros. O pacote limpo não as inclui. Só adicione imagens ao diretório `covers/` se o uso e a redistribuição forem autorizados pelos titulares. A interface apresenta um substituto textual quando uma capa não existe.

A tarefa Gradle `syncDesktopAssets` copia os recursos do diretório `composeResources/files/assets` para `src/desktopMain/resources/assets` durante a compilação. A segunda pasta é gerada e não deve ser editada manualmente nem versionada.

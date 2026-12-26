# Recursos visuais e direitos

## Origem dos recursos compartilhados

A origem canônica das capas e das imagens de marca usadas pelas telas compartilhadas é:

`src/commonMain/resources/assets/`

- `covers/`: capas referenciadas por `Book.coverAsset`.
- `branding/`: emblemas e elementos visuais usados pela Biblioteca e pela aplicação.

Esses arquivos podem existir apenas na cópia local do projeto e são ignorados pelo Git. Capas de publicações pertencem a terceiros: só mantenha ou redistribua imagens para as quais exista autorização. Quando uma capa não está disponível, a Biblioteca usa um substituto visual.

## Como cada plataforma recebe os arquivos

O source set `commonMain` mantém os arquivos-fonte, mas o módulo `:shared` configura `resources.setSrcDirs(emptyList())`; portanto, a pasta `commonMain/resources/assets` não é empacotada automaticamente como recurso do módulo compartilhado.

- **Android:** a tarefa `prepareCommonAndroidAssets` copia `commonMain/resources/assets` para `src/androidApp/build/generated/commonAndroidAssets`, omitindo `branding/tormenta-app.ico`, que é um formato exclusivo do Windows. O diretório gerado é registrado como origem de assets do Android.
- **Desktop:** `syncDesktopAssets` copia as imagens compartilhadas para `src/desktopMain/resources/assets`, que é uma pasta gerada e ignorada pelo Git. O carregador JVM lê as imagens desse classpath.
- **Ponte JavaScript:** `src/commonMain/resources/anyflip-reader-bridge.js` é a origem única; as tarefas de cada plataforma geram as cópias de runtime necessárias.

A pasta `src/desktop/src/desktopMain/resources/assets/` não deve ser editada manualmente. Ela é saída de sincronização do Gradle e será regenerada durante a preparação dos recursos.

## Recursos específicos do Desktop

As fontes Noto e sua licença ficam em `src/desktop/src/desktopMain/composeResources/files/assets/fonts/`. A pasta `OFL-NOTO.txt` acompanha os arquivos `.ttf`. `syncDesktopAssets` também as copia para o classpath JVM utilizado pelo aplicativo.

O ícone `tormenta-app.ico` usado pelo `jpackage` permanece em `src/desktop/src/desktopMain/composeResources/files/assets/branding/`, pois é consumido diretamente pela configuração de distribuição Windows. Ele não é um recurso compartilhado nem é incluído no APK Android.

Capas e imagens de marca que também existam em `composeResources/files/assets/covers/` ou em `composeResources/files/assets/branding/` são cópias redundantes quando forem idênticas aos arquivos em `commonMain/resources/assets`. A auditoria remove somente essas cópias byte a byte; mantém a origem comum e preserva o `.ico` do instalador.

## Regras de redistribuição

- Não publique capas ou marcas locais sem autorização para redistribuição.
- Preserve a licença SIL Open Font License junto às fontes Noto.
- Não remova o ícone `.ico` do diretório de recursos do Desktop se quiser manter o ícone personalizado do instalador Windows.
- Se um recurso local não existir, o aplicativo deve continuar funcional com o fallback visual correspondente.

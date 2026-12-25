# Correções de imagens, responsividade e leitor

Esta revisão do projeto inclui:

- Leitura de capas PNG, JPG/JPEG, GIF, BMP e WebP. O suporte WebP usa `org.sejda.imageio:webp-imageio` integrado ao `ImageIO`.
- Sincronização automática, pelo Gradle, de `composeResources/files/assets` para `resources/assets` antes de `desktopProcessResources`, garantindo que capas e fontes estejam no classpath JVM.
- `scripts/windows/COPIAR-RECURSOS.bat` continua disponível para cópia e conferência manual.
- Barra lateral compacta com rótulos quando a janela fica estreita.
- Cabeçalho mais baixo em janelas com pouca altura, busca reorganizada e filtros com rolagem horizontal.
- Grade adaptativa; os cartões mantêm capa, título, categoria e botões juntos.
- A grade volta ao início quando categoria ou busca mudam.
- Capas preservam a proporção integral com `ContentScale.Fit`.
- Configurações e diálogos longos permitem rolagem vertical.
- Ferramentas do leitor reorganizadas em linhas flexíveis, sem depender de uma única largura fixa.
- Botão para maximizar/restaurar a janela dentro do leitor e tratamento de tela cheia solicitado pelo Chromium.

## Onde colocar as capas

As imagens fonte devem ficar em `src/desktop/src/desktopMain/composeResources/files/assets/covers/`. O Gradle copia esse conteúdo para `src/desktop/src/desktopMain/resources/assets/` automaticamente antes de processar os recursos da aplicação. O caminho em `coverAsset` é relativo a `assets/`, por exemplo `covers/nome-da-capa.png`.

Use uma extensão correspondente ao conteúdo real do arquivo. Renomear WebP para `.png` não converte a imagem. Quando o arquivo não existe ou não pode ser decodificado, o cartão mostra a capa substituta do aplicativo e o console registra o caminho com erro.

## Limite da verificação desta revisão

Foram verificadas as referências às dez capas do catálogo, a presença e leitura das imagens PNG, os arquivos de fonte e a estrutura dos blocos Kotlin/Gradle. A compilação Gradle completa não pôde ser executada neste ambiente porque o acesso a `services.gradle.org` falhou por resolução DNS. Portanto, a integração ainda precisa ser compilada e testada no Windows do projeto antes de gerar o instalador.

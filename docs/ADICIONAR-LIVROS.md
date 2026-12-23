# Manutenção do catálogo de leitura

## Catálogo somente para consulta

O Tormenta Livros apresenta um catálogo principal mantido no próprio projeto. A interface não oferece cadastro, edição ou exclusão de livros pelo usuário. A biblioteca é destinada ao acesso às publicações e ao leitor integrado.

Para que um título entre no catálogo, o responsável pelo projeto deve conferir previamente:

- se o título pertence ao escopo editorial de Tormenta20;
- se o endereço de leitura abre a publicação correta;
- se a capa pode ser utilizada no aplicativo;
- se título, autores e edição estão identificados por uma fonte confiável;
- se o uso do endereço e dos materiais respeita os direitos dos titulares.

Os registros ficam em `desktop/src/desktopMain/kotlin/br/com/tormenta/companion/data/local/CatalogoInicial.kt`.

## Campos de cada publicação

- `id`: identificador estável, usado na restauração das abas;
- `title`: título exibido;
- `category`: categoria usada pelos filtros;
- `description`: descrição original e curta;
- `readerUrl`: endereço de leitura integrado;
- `coverLabel`: texto alternativo visual;
- `coverAsset`: caminho relativo da capa;
- `officialPageUrl`: página da publicação no site da editora, quando disponível;
- `editionInfo`: indicação da edição;
- `authors`: créditos bibliográficos.

`officialPageUrl` nunca substitui `readerUrl`. A página da editora abre no navegador padrão; o endereço de leitura abre dentro do aplicativo.

## Capas

Coloque capas autorizadas em `desktop/src/desktopMain/composeResources/files/assets/covers/` e use o caminho relativo em `coverAsset`, por exemplo `covers/guia-de-npcs.png`. O Gradle sincroniza os arquivos para os recursos JVM utilizados pelo aplicativo desktop.

O nome e a extensão precisam corresponder exatamente ao arquivo. Declarar `coverAsset` não cria nem baixa a imagem: o arquivo deve existir no projeto.

## Dados antigos

Versões anteriores permitiam uma coleção pessoal. Essa função foi retirada da interface e do contrato do repositório. Arquivos antigos de coleção não são carregados nem exibidos; o aplicativo não os apaga automaticamente, evitando perda de dados sem solicitação explícita.


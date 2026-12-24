# Manutenção do catálogo de leitura

## Catálogo somente para consulta

O Tormenta Livros apresenta um catálogo principal mantido no próprio projeto. A interface não oferece cadastro, edição ou exclusão de livros pelo usuário.

Um título só deve entrar no catálogo depois de conferir:
- o escopo editorial de Tormenta20;
- se o endereço abre a publicação correta;
- se título, autores e edição estão identificados;
- se o uso do endereço e de eventuais recursos gráficos respeita os direitos dos titulares.

Os registros ficam em `shared/src/commonMain/kotlin/br/com/tormenta/companion/data/local/CatalogoInicial.kt`. Como o catálogo é independente de plataforma, a mesma lista pode ser consumida pelo desktop e por uma futura aplicação Android.

## Campos de cada publicação

- `id`: identificador estável, usado na restauração das abas;
- `title`: título exibido;
- `category`: categoria usada pelos filtros;
- `description`: descrição curta;
- `readerUrl`: endereço de leitura integrado;
- `coverLabel`: texto substituto quando não há imagem local;
- `coverAsset`: caminho relativo de eventual imagem local;
- `officialPageUrl`: página da publicação no site da editora, quando disponível;
- `editionInfo`: indicação da edição;
- `authors`: créditos bibliográficos.

`officialPageUrl` nunca substitui `readerUrl`. A página da editora abre no navegador padrão; o endereço de leitura abre dentro do aplicativo.

## Imagens locais

A interface funciona sem capas locais: nesse caso, apresenta um substituto textual baseado em `coverLabel`. O repositório público não inclui capas nem identidade visual de terceiros. Não altere o `.gitignore` para incluir materiais gráficos reservados no repositório.

## Dados antigos

Versões anteriores permitiam uma coleção pessoal. Essa função foi retirada da interface e do contrato do repositório. Arquivos antigos de coleção não são carregados nem exibidos; o aplicativo não os apaga automaticamente, evitando perda de dados sem solicitação explícita.

# Recursos gráficos e licenças

O projeto utiliza as fontes Noto e o aviso SIL Open Font License 1.1 em `desktop/src/desktopMain/composeResources/files/assets/fonts/`.

A identidade visual da aplicação volta a utilizar o emblema visto na versão original. O pacote de análise não continha o arquivo mestre da logo; o recurso incluído foi recuperado visualmente da captura da interface original enviada pelo mantenedor. O ícone de janela foi derivado do mesmo recurso para manter consistência visual. A pasta `branding` permanece ignorada pelo Git público, pois marcas e materiais gráficos podem ter direitos e condições de redistribuição próprios.

Capas, imagens e arquivos completos dos livros não fazem parte deste pacote de código-fonte. Os cartões da biblioteca podem usar recursos locais no ambiente do mantenedor; a cópia pública do projeto não depende dessas imagens para compilar.

O Gradle sincroniza os recursos em `composeResources/files/assets` para `desktop/src/desktopMain/resources/assets/` antes do processamento JVM. A segunda pasta é gerada e não deve ser editada manualmente nem versionada.

A licença MIT cobre somente o código original deste repositório. Ela não concede direitos sobre nomes, marcas, logotipos, símbolos, projetos gráficos, capas, ilustrações, textos ou livros de Tormenta20.

O aplicativo armazena endereços e metadados do catálogo. Não incorpora PDFs nem hospeda os arquivos completos dos livros. A autorização, a disponibilidade e os termos de acesso das publicações externas são definidos pelos respectivos titulares e serviços.

Antes de adicionar qualquer recurso de terceiros, verifique se a licença ou autorização abrange o uso pretendido e a redistribuição correspondente. Consulte também a [Licença Aberta de Tormenta20 da Jambô](https://jamboeditora.com.br/licenca-aberta/).

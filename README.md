# Tormenta Livros

Biblioteca desktop comunitária para organizar e abrir publicações de **Tormenta20** em um só lugar.

O objetivo é facilitar a consulta durante as sessões: capas, categorias, busca na biblioteca, leitor integrado em abas e restauração da sessão. O catálogo é somente leitura e contém apenas as publicações cadastradas pelo mantenedor.

> Projeto independente, sem vínculo ou endosso da Jambô Editora. Tormenta20, seus nomes, marcas e materiais pertencem aos respectivos titulares.

## Recursos

- Acervo principal com publicações que possuem endereço de leitura configurado.
- Nenhum cartão de “Em breve”: itens sem leitor não aparecem na biblioteca.
- Abas independentes para abrir vários livros e alternar entre eles.
- Restauração das abas e do último endereço registrado.
- Pesquisa no texto que a página do leitor disponibiliza ao Chromium.
- Busca e filtros por título e categoria na biblioteca.
- Detalhes de cada publicação e link para a página da editora, quando identificado.
- Catálogo somente para consulta: os usuários acessam os livros disponíveis, sem cadastro de materiais pela interface.
- Tema claro e escuro com paleta vinho, dourado, grafite e pergaminho.
- Biblioteca com grade adaptativa, cartões de proporção consistente e capas exibidas sem corte.
- Tipografia local Noto Sans/Noto Serif Display (SIL OFL 1.1) e ícones vetoriais desenhados no Compose.
- Sincronização automática das capas, artes e fontes para os recursos JVM durante o processamento Gradle.
- Limpeza visual de elementos de publicidade e restrição de navegação fora do leitor do livro.

A pesquisa do leitor depende do conteúdo que o site publica e expõe ao navegador. Páginas em imagem/canvas ou que não ofereçam texto pesquisável podem não ser localizáveis pela busca do Chromium.

A direção visual e os pontos de adaptação estão descritos em [`docs/DESIGN-SYSTEM.md`](docs/DESIGN-SYSTEM.md); a matriz de verificação por tamanho de janela está em [`docs/TESTES-RESPONSIVIDADE-WINDOWS.md`](docs/TESTES-RESPONSIVIDADE-WINDOWS.md). As fontes Noto são distribuídas sob SIL Open Font License 1.1; consulte o aviso em `desktop/src/desktopMain/composeResources/files/assets/fonts/OFL-NOTO.txt`.

## Catálogo e escopo

O projeto é específico para **Tormenta20**. Não mistura automaticamente livros de edições anteriores de Tormenta, romances, quadrinhos, acessórios, baralhos ou materiais da Iniciativa T20.

O catálogo atual reúne dez publicações: os sete títulos que vieram do aplicativo Android de origem e três títulos adicionais incorporados ao projeto desktop. A entrada do Livro Básico usa a Edição Jogo do Ano e preserva o identificador do livro para restaurar abas salvas. A auditoria editorial e os links da editora ficam em [`docs/CATALOGO-T20.md`](docs/CATALOGO-T20.md). A auditoria das rotas de leitura do AnyFlip está em [`docs/LEITORES-ANYFLIP.md`](docs/LEITORES-ANYFLIP.md). A página comercial da Jambô muda com o tempo e agrega livros, campanhas, PDFs curtos e acessórios; a quantidade de resultados dessa página não é uma contagem de livros.

Para incluir outro título no acervo principal, confirme que ele pertence à linha Tormenta20, que o leitor abre a publicação correta e que edição e metadados estão identificados. Alguns leitores podem estar hospedados em contas de terceiros: essa procedência deve ser documentada e não significa que o upload seja oficial da Jambô. O projeto não hospeda nem redistribui os livros.

## Executar no computador

### Requisitos para desenvolvimento

- Windows 10 ou 11, 64 bits (para executar e empacotar a versão Windows).
- JDK 21.
- Conexão com a internet na primeira sincronização do Gradle e na preparação do leitor JCEF.

### Abrir no Android Studio ou IntelliJ IDEA

1. Baixe ou clone este repositório.
2. Abra a pasta que contém `settings.gradle.kts`.
3. Configure o **Gradle JDK** como um JDK completo 21 (não apenas o JBR/JRE do Android Studio).
4. Aguarde a sincronização do Gradle.
5. No seletor de configurações ao lado do botão verde **Run**, escolha **Executar Tormenta Livros** e clique em Run.

Para gerar EXE/MSI, o Gradle precisa enxergar `jpackage.exe`. Se aparecer `jpackage.exe is missing`, instale o Eclipse Temurin JDK 21 e selecione-o em **Settings → Build, Execution, Deployment → Build Tools → Gradle → Gradle JDK**. O JBR do Android Studio pode executar o app, mas a distribuição fornecida com a IDE não necessariamente inclui as ferramentas de empacotamento. Consulte [`docs/JDK-EMPACOTAMENTO-WINDOWS.md`](docs/JDK-EMPACOTAMENTO-WINDOWS.md).

O projeto já inclui duas configurações compartilhadas em `.idea/runConfigurations`:

- **Executar Tormenta Livros** — executa `:desktop:run` para abrir o aplicativo.
- **Gerar instalador Windows (EXE)** — executa `:desktop:packageExe` e cria o instalador do Windows.

Para criar o instalador, selecione **Gerar instalador Windows (EXE)** no mesmo seletor e clique em Run. A compilação do instalador deve ser feita em Windows com JDK 21 e WiX Toolset instalado.

Se as configurações não aparecerem, use **File → Sync Project with Gradle Files** e reabra **Run → Edit Configurations**. O Android Studio carrega configurações compartilhadas armazenadas em `.idea/runConfigurations`.

Como alternativa, os arquivos `executar.bat`, `gerar-instalador-exe.bat` e `gerar-instalador-msi.bat` continuam disponíveis na pasta principal. Os dois scripts de instalador procuram automaticamente um JDK 21 completo em `JAVA_HOME` e nos diretórios padrão de instalação.

O leitor utiliza JCEF/Chromium. Na primeira inicialização, os componentes nativos são preparados em `%APPDATA%\TormentaLivros\jcef`.

## Instalar como um aplicativo normal do Windows

O projeto usa o empacotamento nativo do Compose Desktop, baseado no `jpackage`. Os instaladores EXE e MSI incluem o runtime Java necessário; o usuário final não precisa instalar o JDK.

### Criar o instalador EXE

Execute `gerar-instalador-exe.bat` ou:

```powershell
.\gradlew.bat :desktop:packageExe
```

### Criar o instalador MSI

Execute `gerar-instalador-msi.bat` ou:

```powershell
.\gradlew.bat :desktop:packageMsi
```

Os instaladores são gerados em `desktop\build\compose\binaries\main\exe` e `desktop\build\compose\binaries\main\msi`.

O empacotamento Windows precisa ser executado no Windows. O JDK 21 `jpackage` exige WiX Toolset 3.0 ou posterior para gerar instaladores Windows. O instalador é por usuário, cria atalho no Menu Iniciar e registra o aplicativo na lista de programas instalados. A remoção é feita por **Configurações do Windows → Aplicativos → Aplicativos instalados → Tormenta Livros → Desinstalar**.

A desinstalação preserva a sessão e as preferências. Para apagar também os dados, remova `%APPDATA%\TormentaLivros` depois de desinstalar.

O instalador usa o ícone incluído em `desktop/src/desktopMain/composeResources/files/assets/branding/tormenta-app.ico`. Durante o processamento Gradle, esse recurso é sincronizado automaticamente para a pasta de recursos JVM.

## Dados locais

Os dados ficam em `%APPDATA%\TormentaLivros`:

- `session.json`: abas e endereços salvos.
- `settings.json`: tema e preferência de restauração.
- arquivos `books.json` e `my-books.json` de versões antigas não são carregados; permanecem no disco, sem serem exibidos ou alterados pela versão atual.
- `jcef/` e `chromium/`: perfil e componentes locais do leitor.

Os dados são locais ao computador; ainda não há sincronização entre os participantes da mesa.

## Estrutura do projeto

```text
desktop/src/desktopMain/kotlin/br/com/tormenta/companion/
├── browser/          # JCEF, limpeza visual e política de navegação
├── data/local/       # Catálogo inicial, recursos e persistência JSON
├── domain/model/     # Modelos de domínio
├── domain/repository/# Contratos dos repositórios
└── ui/               # Biblioteca, leitor e configurações

docs/                 # Catálogo, instalação, assets e manutenção
.github/workflows/    # Verificação automatizada do projeto
```

## Publicar no GitHub

O repositório inclui `LICENSE`, `CONTRIBUTING.md`, `THIRD-PARTY-NOTICES.md`, `.gitignore` e uma verificação automatizada para Windows. O script `publicar-github.ps1` cria o repositório público `JorgeALDev/Tormenta-Livros`, configura `origin` e envia a branch `main`. Para publicar o instalador, gere o EXE e execute `publicar-release.ps1`; ele cria a Release e anexa o arquivo. Consulte `docs/PUBLICAR-GITHUB.md`.

**Materiais gráficos:** os arquivos atualmente incluídos em `desktop/src/desktopMain/composeResources/files/assets/` são distribuídos com autorização específica declarada pelo mantenedor. Eles não são cobertos pela licença MIT do código e continuam pertencendo aos respectivos titulares. As cópias sincronizadas em `desktop/src/desktopMain/resources/assets/` são geradas pelo Gradle e ignoradas pelo Git para evitar duplicação. Consulte `docs/ASSETS-E-DIREITOS.md` antes de adicionar qualquer material novo. O aplicativo não hospeda PDFs nem arquivos completos dos livros.

## Licença

O código original deste projeto é disponibilizado sob MIT. Essa licença não concede direitos sobre Tormenta20, marcas, capas, ilustrações, livros, textos ou dependências de terceiros. Consulte [`LICENSE`](LICENSE) e [`THIRD-PARTY-NOTICES.md`](THIRD-PARTY-NOTICES.md).

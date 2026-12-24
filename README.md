# Tormenta Livros

**Versão de desenvolvimento: 1.2.0**

Aplicativo para Windows e Android que organiza um catálogo de publicações de Tormenta20 e abre os leitores web em uma interface adaptada a cada plataforma.

O aplicativo é um projeto independente. Não é afiliado nem endossado pela Jambô Editora ou pelo AnyFlip. Os endereços de leitura são externos; disponibilidade e conteúdo pertencem aos respectivos publicadores.

## Direção desta versão

A versão 1.2.0 reúne as funções do aplicativo Windows e Android sobre os mesmos modelos e regras compartilhados. A apresentação se adapta a cada plataforma, sem tentar tornar uma tela de desktop idêntica à de um celular.

- O AnyFlip mantém todos os controles de leitura da publicação: navegação, página, zoom, pesquisa, miniaturas, sumário e demais ferramentas que o publicador disponibilizar.
- O Tormenta Livros não apresenta uma segunda barra para duplicar os controles internos do livro.
- O menu do aplicativo concentra abas e sessões, duplicação, painel secundário, leitura dividida, favoritos/anotações locais, modo foco, tela cheia, biblioteca e configurações.
- A ponte JavaScript informa o estado da página e restaura a posição salva quando o leitor oferece essa capacidade; não substitui os comandos nativos do AnyFlip.
- O catálogo, modelos de sessão, configurações e dados pessoais são compartilhados em Kotlin Multiplatform.
- Windows usa Compose Desktop + JCEF; Android usa Compose + WebView.
- As sessões já abertas permanecem vivas ao alternar abas durante a execução atual; novos navegadores são criados sob demanda.
- A leitura dividida exibe até duas sessões quando a largura útil permite. Em janelas menores, a segunda sessão permanece aberta, mas não ocupa espaço visível.
- Favoritos e anotações locais são dados próprios do Tormenta Livros, separados dos recursos nativos do AnyFlip.

A prioridade é preservar o estado JavaScript de cada publicação durante a sessão atual. Uma sessão já visitada continua consumindo recursos até ser fechada; a economia inicial vem de adiar a criação de navegadores ainda não visualizados.

## Recursos

- Catálogo de dez publicações, organizado por título e categoria.
- Abas e sessões independentes, inclusive para abrir o mesmo livro mais de uma vez.
- Leitura dividida e divisor redimensionável em janelas largas.
- Controles nativos do AnyFlip mantidos na própria publicação.
- Menu de aplicativo para sessões, favoritos/anotações locais, foco, tela cheia e configurações.
- Persistência local da sessão, preferências, favoritos e anotações.
- Layout desktop adaptável a janelas pequenas e médias.
- Layout Android adaptável a celular, tablet, orientação e multi-window.
- Tema claro e escuro.

A restauração de página depende de o leitor AnyFlip expor um indicador/campo reconhecível. Os demais controles pertencem à publicação e podem variar de um livro para outro. O desempenho final do JCEF e das animações deve ser medido em execução real; a redução de trabalho da ponte não garante uma taxa de quadros específica.

A integração e os limites estão descritos em [`docs/INTEGRACAO-ANYFLIP.md`](docs/INTEGRACAO-ANYFLIP.md). A matriz de validação manual está em [`docs/TESTES-INTEGRACAO-ANYFLIP.md`](docs/TESTES-INTEGRACAO-ANYFLIP.md). A disponibilidade ao vivo das ferramentas nativas varia conforme a publicação.

## Arquitetura

```text
Tormenta-Livros/
├── shared/
│   └── src/
│       ├── commonMain/   # Modelos, contratos, catálogo e regras Kotlin puro
│       └── commonTest/   # Testes independentes de plataforma
│
├── desktop/
│   └── src/
│       ├── desktopMain/  # Compose Desktop, JCEF e persistência Windows/JVM
│       └── desktopTest/  # Testes da integração desktop
│
├── androidApp/
│   └── src/
│       ├── main/         # Activity, Compose, WebView e persistência Android
│       ├── test/         # Testes locais de sessão e dados pessoais
│       └── androidTest/  # Teste instrumentado de inicialização
│
├── docs/
├── gradle/
└── .github/workflows/
```

`shared` contém modelos, contratos, catálogo, comandos de leitura e regras de domínio em `commonMain`, com destinos JVM e Android. `androidApp` é um aplicativo Android separado, com interface Compose, persistência local e leitor WebView. Código de AWT, Swing e JCEF permanece exclusivo de `desktop`. Consulte [`docs/ANDROID.md`](docs/ANDROID.md) e [`docs/TESTES-ANDROID.md`](docs/TESTES-ANDROID.md).

## Requisitos para desenvolver

- Windows 10 ou 11, 64 bits, para executar e empacotar a versão Windows.
- JDK 21 instalado para a toolchain JVM do desktop e dos testes compartilhados; o Gradle usa o JDK 25 definido em `gradle/gradle-daemon-jvm.properties` para executar o daemon.
- Conexão à internet na primeira sincronização Gradle e na preparação inicial do JCEF.
- WiX Toolset compatível para gerar instaladores EXE/MSI no Windows.


## Desenvolvimento Android

O primeiro aplicativo Android está no módulo `androidApp`. Ele compartilha catálogo, modelos de sessão e comandos de leitura pelo módulo `shared`; a interface usa Compose e a publicação é exibida em Android WebView.

Requisitos: JDK 25 para o daemon Gradle configurado pelo wrapper e Android SDK Platform 37.1 (Build Tools 36.0.0). O destino Android da biblioteca `shared` gera bytecode JVM 11; o destino desktop mantém a toolchain JDK 21. A versão mínima do aplicativo é Android 7.0 (API 24).

Comandos no PowerShell, na raiz do projeto:

```powershell
.\gradlew.bat :shared:jvmTest
.\gradlew.bat :androidApp:testDebugUnitTest
.\gradlew.bat :androidApp:assembleDebug
.\gradlew.bat :androidApp:connectedDebugAndroidTest
```

O APK de desenvolvimento é gerado em `androidApp\build\outputs\apk\debug\androidApp-debug.apk`. O fluxo Android automatizado está em `.github/workflows/android-check.yml`; ele executa testes de unidade, monta o APK e roda o teste de inicialização em emulador.

O Android usa uma WebView por sessão aberta e mantém os navegadores em memória ao alternar abas. Em celulares, uma sessão fica visível por vez; em tablets com espaço suficiente, duas sessões podem ser exibidas lado a lado. Favoritos, anotações, abas e estado de leitura são locais ao dispositivo.

## Abrir e executar

Abra a pasta raiz (a que contém `settings.gradle.kts`) no Android Studio ou IntelliJ IDEA. Aguarde a sincronização Gradle e execute:

```powershell
.\gradlew.bat :desktop:run
```

Para compilar e testar Windows e código compartilhado:

```powershell
.\gradlew.bat :shared:jvmTest
.\gradlew.bat :desktop:compileKotlinDesktop
.\gradlew.bat :desktop:desktopTest
```

Para testar o aplicativo Android e gerar um APK de desenvolvimento:

```powershell
.\gradlew.bat :androidApp:testDebugUnitTest
.\gradlew.bat :androidApp:assembleDebug
```

O APK de desenvolvimento é gerado em `androidApp/build/outputs/apk/debug/androidApp-debug.apk`. Para o teste instrumentado, conecte um emulador ou dispositivo e execute `:androidApp:connectedDebugAndroidTest`.

## Gerar instalador Windows

O projeto procura automaticamente um JDK completo 21+ com `javac` e `jpackage`, inclusive em `%USERPROFILE%\.gradle\jdks` e `%USERPROFILE%\.jdks`. O Gradle pode continuar usando o JBR do Android Studio para as tarefas normais.

```powershell
.\gradlew.bat :desktop:packageExe
.\gradlew.bat :desktop:packageMsi
```

Os instaladores ficam em:

```text
desktop/build/compose/binaries/main/exe/
desktop/build/compose/binaries/main/msi/
```

O runtime Java é empacotado no instalador. O primeiro uso do JCEF ainda precisa preparar seus componentes nativos e requer conexão à internet.

## Dados locais

As preferências, sessão e perfil Chromium ficam em `%APPDATA%\TormentaLivros`:

- `session.json`: abas e endereços salvos;
- `settings.json`: tema e restauração da sessão;
- `reader-personal-data.json`: favoritos e anotações locais por livro/página;
- `jcef/` e `chromium/`: componentes e perfil local do leitor.

A pasta de dados é preservada ao desinstalar. Para remover também os dados, exclua `%APPDATA%\TormentaLivros` depois da desinstalação.

## Recursos gráficos e licenças

O projeto utiliza a identidade visual incluída na versão original e as fontes Noto, acompanhadas do aviso SIL Open Font License 1.1. Capas e imagens dos livros não fazem parte deste pacote de análise.

O código original é distribuído sob MIT. Essa licença não se estende a marcas, capas, ilustrações, livros, publicações externas ou dependências de terceiros. Consulte [`LICENSE`](LICENSE), [`THIRD-PARTY-NOTICES.md`](THIRD-PARTY-NOTICES.md) e [`docs/ASSETS-E-DIREITOS.md`](docs/ASSETS-E-DIREITOS.md).

## Documentação

- [`docs/ARQUITETURA.md`](docs/ARQUITETURA.md) — arquitetura compartilhada e adaptadores Desktop/Android.
- [`docs/RELEASE-NOTES-v1.2.0.md`](docs/RELEASE-NOTES-v1.2.0.md) — paridade Desktop/Android e simplificação da integração AnyFlip.
- [`docs/PLANO-EVOLUCAO-LEITURA.md`](docs/PLANO-EVOLUCAO-LEITURA.md) — gestão de sessões, multitarefa e leitura dividida.
- [`docs/INTEGRACAO-ANYFLIP.md`](docs/INTEGRACAO-ANYFLIP.md) — estado de página, restauração e responsabilidade dos controles nativos.
- [`docs/TESTES-INTEGRACAO-ANYFLIP.md`](docs/TESTES-INTEGRACAO-ANYFLIP.md) — matriz manual de validação dos dez leitores.
- [`docs/LEITORES-ANYFLIP.md`](docs/LEITORES-ANYFLIP.md) — auditoria das rotas e diferenças entre publicações.
- [`docs/INSTALACAO-WINDOWS.md`](docs/INSTALACAO-WINDOWS.md) — execução, empacotamento e remoção.
- [`docs/TESTES-RESPONSIVIDADE-WINDOWS.md`](docs/TESTES-RESPONSIVIDADE-WINDOWS.md) — matriz de teste manual.
- [`docs/ANDROID.md`](docs/ANDROID.md) — arquitetura, requisitos e comandos do aplicativo Android.
- [`docs/TESTES-ANDROID.md`](docs/TESTES-ANDROID.md) — matriz de validação em celular e tablet.
- [`docs/CATALOGO-T20.md`](docs/CATALOGO-T20.md) — escopo e auditoria editorial do catálogo.

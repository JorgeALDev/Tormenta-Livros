# Tormenta Livros

**Versão de desenvolvimento: 1.2.0**

Aplicativo para Windows e Android que organiza um catálogo de publicações de Tormenta20 e abre leitores web em uma interface adaptada a cada plataforma.

O aplicativo é um projeto independente. Não é afiliado nem endossado pela Jambô Editora ou pelo AnyFlip. Os endereços de leitura são externos; disponibilidade e conteúdo pertencem aos respectivos publicadores.

## Direção do projeto

- Android e Windows compartilham modelos, regras e os primeiros componentes de interface Compose Multiplatform.
- `commonMain` concentra código independente de plataforma: domínio, estado, ViewModels, tema e componentes compartilhados.
- As telas completas ainda estão em migração; por enquanto, `androidApp` e `desktop` também mantêm suas telas principais, além das integrações nativas Android/WebView e janela/JCEF.
- O Gradle mantém três módulos (`:shared`, `:androidApp` e `:desktop`), agrupados fisicamente dentro de `src/` para facilitar a navegação.
- O AnyFlip mantém seus próprios controles de leitura. O Tormenta Livros não cria uma segunda barra para duplicar zoom, pesquisa, miniaturas ou sumário.
- A biblioteca, abas, comandos, preferências e dados pessoais seguem as mesmas regras nas duas plataformas, com disposição adaptada ao espaço disponível.

## Estrutura do projeto

```text
Tormenta-Livros/
├── src/
│   ├── build.gradle.kts       # Módulo Gradle :shared
│   ├── commonMain/            # Domínio, MVVM, tema, componentes e recursos comuns
│   ├── commonTest/            # Testes da lógica compartilhada
│   ├── androidApp/            # Módulo Gradle :androidApp
│   │   ├── build.gradle.kts
│   │   └── src/main/          # Activity, WebView e APIs Android
│   └── desktop/               # Módulo Gradle :desktop
│       ├── build.gradle.kts
│       └── src/desktopMain/   # Compose Desktop, JCEF e APIs JVM
├── scripts/windows/           # Utilitários opcionais de execução e empacotamento
├── docs/                      # Documentação técnica e guias
├── gradle/                    # Wrapper e configuração Gradle
├── build.gradle.kts
├── settings.gradle.kts
├── gradlew
└── gradlew.bat
```

Os nomes `:shared`, `:androidApp` e `:desktop` foram preservados no Gradle. Somente seus diretórios físicos mudaram. `settings.gradle.kts` aponta cada módulo para a pasta correspondente dentro de `src/`.

## Arquitetura e responsabilidades

### `src/commonMain` — módulo Gradle `:shared`

- `domain/`: modelos e regras que não dependem de Android ou Desktop.
- `data/`: catálogo e contratos de repositório.
- `presentation/`: ViewModels e estados expostos por `StateFlow`.
- `ui/`: tema, componentes Compose e telas que estão sendo migradas gradualmente.

A migração das telas completas ainda é progressiva. Não se deve presumir que todo o layout já esteja compartilhado: Biblioteca, leitor e configurações devem ser migrados em etapas, removendo versões específicas somente depois da validação nos dois ambientes.

### `src/androidApp`

Ponto de entrada Android, Activity, WebView por sessão, armazenamento e ciclo de vida Android. Depende do módulo `:shared`.

### `src/desktop`

Ponto de entrada Desktop, janela, JCEF/SwingPanel, armazenamento JVM e integrações do Windows. Depende do módulo `:shared`.

## Recursos

- Catálogo de dez publicações, organizado por título e categoria.
- Abas e sessões independentes, inclusive para abrir o mesmo livro mais de uma vez.
- Leitura dividida adaptativa; divisor redimensionável no Desktop com limites de largura e proporção.
- Controles nativos do AnyFlip mantidos na própria publicação.
- Menu do aplicativo para sessões, favoritos/anotações locais, modo foco, janela e configurações.
- Persistência local de sessão, preferências, favoritos e anotações.
- Layout Android adaptável a celular, tablet, orientação e multi-window.
- Layout Desktop adaptável a janelas pequenas e grandes.
- Tema claro e escuro.

A leitura dividida exige largura útil suficiente para manter pelo menos 480 dp por publicação, além do divisor, e altura mínima. Em janelas menores, a segunda sessão permanece aberta, mas não ocupa espaço visível. No Desktop, o divisor respeita limites de proporção e largura mínima por painel. No Android, a divisão é equilibrada.

A restauração de página depende de o leitor AnyFlip expor um indicador/campo reconhecível. Os controles de zoom, pesquisa, sumário e navegação pertencem à publicação e podem variar de um livro para outro.

## Requisitos de desenvolvimento

- Windows 10 ou 11, 64 bits, para executar e empacotar a versão Windows.
- JDK 21 para a toolchain JVM e os testes compartilhados; o Gradle usa o JDK configurado em `gradle/gradle-daemon-jvm.properties` para executar o daemon.
- Android SDK Platform 37.1 e Build Tools 36.0.0 para compilar Android.
- Conexão à internet para a primeira sincronização Gradle e preparação inicial do JCEF.
- WiX Toolset compatível para gerar instaladores EXE/MSI no Windows.

Abra a pasta raiz (a que contém `settings.gradle.kts`) no Android Studio ou IntelliJ IDEA.

## Executar Desktop

Pelo PowerShell, na raiz:

```powershell
.\gradlew.bat :desktop:run
```

Ou use o atalho em `scripts/windows/executar.bat`.

## Verificar Desktop e código compartilhado

```powershell
.\gradlew.bat :shared:jvmTest
.\gradlew.bat :desktop:compileKotlinDesktop
.\gradlew.bat :desktop:desktopTest
```

## Compilar Android

```powershell
.\gradlew.bat :androidApp:testDebugUnitTest
.\gradlew.bat :androidApp:assembleDebug
```

O APK de desenvolvimento é gerado em `src/androidApp/build/outputs/apk/debug/androidApp-debug.apk`. Para o teste instrumentado, conecte um emulador ou dispositivo e execute `:androidApp:connectedDebugAndroidTest`.

## Gerar EXE e APK na mesma pasta

Use a configuração única **Gerar pacote completo** no seletor de execução do Android Studio ou execute `scripts/windows/gerar-pacote-completo.bat`. Os dois artefatos são reunidos em `dist/`, na raiz do projeto. Os nomes são estáveis e as versões anteriores geradas pelo Gradle são removidas após a cópia bem-sucedida.

O comando Gradle equivalente é:

```powershell
.\gradlew.bat :packageAll
```

A tarefa só procura os arquivos EXE/APK depois que `:desktop:packageExe` e `:androidApp:assembleDebug` terminam; isso evita a falha de descoberta prematura do instalador. Consulte `docs/GERAR-PACOTE-COMPLETO.md`.

O runtime Java é empacotado no instalador. O primeiro uso do JCEF ainda precisa preparar seus componentes nativos e requer conexão à internet.

## Recursos e licenças

O pacote de reorganização mantém os avisos de licença, mas não redistribui os arquivos binários das fontes nem imagens de capas de livros. Para manter a tipografia do Desktop, copie os seis arquivos Noto `.ttf` da cópia de segurança para `src/desktop/src/desktopMain/composeResources/files/assets/fonts/` antes de executar o aplicativo. Exemplo no PowerShell (ajuste os dois caminhos para as pastas que você criou):

```powershell
$backup = "C:\caminho\TORMENTA 20 LIVROS - Backup"
$novo = "C:\caminho\TORMENTA 20 LIVROS"
$origem = Join-Path $backup "desktop\src\desktopMain\composeResources\files\assets\fonts"
$destino = Join-Path $novo "src\desktop\src\desktopMain\composeResources\files\assets\fonts"
Copy-Item (Join-Path $origem "*.ttf") $destino -Force
```

As capas locais são opcionais: a Biblioteca usa substitutos textuais quando uma imagem não está presente. Só restaure capas se você tiver autorização para utilizá-las. Consulte `LICENSE`, `docs/ASSETS-E-DIREITOS.md` e `docs/CAPAS-ORGANIZADAS.md`.

## Dados locais

As preferências, sessão e perfil Chromium ficam em `%APPDATA%\TormentaLivros`:

- `session.json`: abas e endereços salvos;
- `settings.json`: tema e restauração da sessão;
- `reader-personal-data.json`: favoritos e anotações locais por livro/página;
- `jcef/` e `chromium/`: componentes e perfil local do leitor.

A pasta de dados é preservada ao desinstalar. Para removê-la, exclua `%APPDATA%\TormentaLivros` depois da desinstalação.

## Utilitários

Os atalhos auxiliares do Windows foram organizados em `scripts/windows/`. O Gradle Wrapper (`gradlew` e `gradlew.bat`) permanece na raiz por ser a entrada oficial de compilação. Os scripts temporários de coleta e limpeza não fazem parte do projeto.

## Documentação

- `docs/ARQUITETURA.md` — arquitetura e responsabilidades por módulo.
- `docs/REORGANIZACAO-ESTRUTURA.md` — nova disposição dos módulos e organização dos scripts.
- `docs/ANDROID.md` — configuração Android.
- `docs/INTEGRACAO-ANYFLIP.md` — estado de página, restauração e limites da integração.
- `docs/TESTES-INTEGRACAO-ANYFLIP.md` — matriz manual de validação dos leitores.
- `docs/PLANO-EVOLUCAO-LEITURA.md` — sessões, multitarefa e leitura dividida.
- `docs/DESIGN-SYSTEM.md` — identidade visual e componentes.

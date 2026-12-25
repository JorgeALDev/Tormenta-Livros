# Arquitetura

## Organização física

```text
Tormenta-Livros/
├── src/
│   ├── build.gradle.kts          # Módulo Gradle :shared
│   ├── commonMain/               # Código compartilhado de produção
│   ├── commonTest/               # Testes compartilhados
│   ├── androidApp/               # Módulo Gradle :androidApp
│   │   ├── build.gradle.kts
│   │   └── src/main/              # Activity, WebView e APIs Android
│   └── desktop/                  # Módulo Gradle :desktop
│       ├── build.gradle.kts
│       └── src/desktopMain/       # Compose Desktop, JCEF e APIs JVM
├── scripts/windows/              # Atalhos opcionais de execução/empacotamento
├── docs/
├── gradle/
├── build.gradle.kts
├── settings.gradle.kts
└── gradlew[.bat]
```

O `settings.gradle.kts` mantém os identificadores Gradle `:shared`, `:androidApp` e `:desktop`, mas aponta cada módulo para seu diretório dentro de `src/`. Assim, os códigos ficam agrupados visualmente sem perder os limites de compilação de cada módulo.

## Módulo Gradle `:shared` (pasta física `src/`)

Contém o código independente de plataforma, sem dependência de AWT, Swing, Compose Desktop, JCEF ou Android UI:

- `commonMain/domain/model`: livros, configurações, estado de abas/sessão, snapshots do leitor, favoritos e anotações locais.
- `commonMain/domain/repository`: contratos dos repositórios.
- `commonMain/domain/service`: regras independentes de plataforma, incluindo políticas do leitor e `DiceRoller`.
- `commonMain/data/local`: catálogo compartilhado.
- `commonMain/presentation`: ViewModels e estados multiplataforma.
- `commonMain/ui`: tema, componentes Compose e partes da interface já migradas.

O módulo é Kotlin Multiplatform, com destinos JVM e Android. A apresentação completa ainda está em migração: as regras, o estado e alguns componentes já são comuns, mas as telas principais não foram todas unificadas nesta versão.

## Módulo Gradle `:desktop` (pasta física `src/desktop/`)

Responsável pela aplicação Windows/Desktop: Compose Desktop, janela, JCEF/SwingPanel, persistência JVM e integração do leitor.

### `browser`

Isola a integração JCEF:

- `BrowserManager`: inicializa o Chromium sob demanda, registra sessões, cria um navegador por sessão e mantém sessões inativas vivas.
- `NavigationPolicy`: restringe navegações principais ao leitor associado ao livro.
- `AnyFlipReaderProfiles`: identifica as dez publicações do catálogo.
- `AnyFlipReaderBridge`: recebe snapshots de estado por `CefMessageRouter` e restaura a página salva durante a sessão.
- `anyflip-reader-bridge.js`: identifica o contador/campo de página e comunica informações mínimas ao Kotlin. Não substitui, reorganiza ou bloqueia os controles nativos do AnyFlip.

Cada sessão possui um `CefBrowser` e um `CefClient` próprios. O `CefApp` e o perfil Chromium são compartilhados pela aplicação. Trocar de aba, ir à Biblioteca ou alterar o painel remove o componente da área visível, mas não encerra o navegador; assim, a sessão JavaScript do flipbook permanece viva durante a execução atual.

Uma instância é encerrada ao fechar sua aba, limpar a sessão ou encerrar o aplicativo. Abas que ainda não foram exibidas são registradas como metadados e não criam um `CefBrowser` até serem abertas.

### `data/local`

Implementa persistência JSON e acesso ao diretório de dados do usuário. `JsonReaderPersonalDataRepository` grava favoritos e anotações locais em `reader-personal-data.json`, dentro do diretório de dados do aplicativo.

### `ui`

Contém as telas Compose Desktop. A UI recebe estado e callbacks; não inicializa diretamente o JCEF nem grava arquivos. A barra de abas e o menu do Tormenta Livros cuidam apenas das funções do aplicativo: sessões, divisão, favoritos/anotações locais, modo foco, tela cheia, biblioteca, configurações e informações.

### `Main.kt`

Coordena sessão, configurações, janela, modo foco, tela cheia, atalhos e visibilidade das sessões. `Esc` e `F11` são interceptados no nível AWT para funcionar mesmo quando o foco do teclado está dentro do JCEF.

## Módulo Gradle `:androidApp` (pasta física `src/androidApp/`)

O aplicativo Android é um módulo separado com `com.android.application`, Compose e AndroidX WebKit:

- `MainActivity`: ponto de entrada e ciclo de vida da Activity.
- `TormentaAndroidApp`: biblioteca, leitor, abas, leitura dividida, navegação e configurações.
- `AndroidReaderManager`: mantém uma WebView por sessão e configura a ponte segura por origem.
- `AndroidRepositories`: persistência local JSON de sessão, preferências, favoritos e anotações.

O Android usa WebView, não JCEF. A comunicação JavaScript usa `WebViewCompat.addWebMessageListener`, limitada à origem HTTPS do leitor AnyFlip e às mensagens aceitas pelo listener. Navegações principais externas à publicação atual são bloqueadas.

## Contrato compartilhado e paridade

O módulo `shared` fornece catálogo, livros, configurações, abas, sessões, favoritos e anotações. Desktop e Android implementam os mesmos comportamentos do aplicativo sobre esses modelos, mas usam componentes de interface e motores de navegador próprios:

- Windows: Compose Desktop + JCEF.
- Android: Compose + WebView.

Paridade significa o mesmo conjunto de recursos e regras. Não significa telas pixel a pixel idênticas: barra de navegação, menus e alvos de toque se adaptam ao dispositivo e à largura útil.

## Controles do leitor AnyFlip

Os comandos que pertencem à publicação — virar páginas, ir a uma página, busca interna, zoom, ajuste, miniaturas, sumário, favoritos e outros controles oferecidos pelo publicador — permanecem na barra nativa do AnyFlip. O Tormenta Livros não cria controles duplicados para essas operações nem remove a identificação, os controles nativos ou o conteúdo do livro. A política de publicidade bloqueia alguns recursos de redes conhecidas e remove apenas elementos DOM explicitamente identificados como anúncios; elementos sem identificação são registrados para diagnóstico, não apagados por heurísticas de posição ou tamanho.

A ponte compartilhada tem escopo limitado:

1. lê o indicador de página quando ele está disponível;
2. detecta o campo de página necessário para restaurar uma posição salva;
3. publica um snapshot simples para o estado da sessão;
4. restaura a página salva quando o leitor disponibiliza essa capacidade.

Não são enviados comandos de zoom, pesquisa, virar página, sumário, miniaturas ou favoritos nativos. Favoritos e anotações locais são recursos próprios do Tormenta Livros e permanecem associados ao livro e ao número da página.

## Layout adaptável

- Desktop: a sidebar vira coluna de ícones em janelas estreitas e pode ser recolhida manualmente em janelas amplas. O menu do leitor usa uma faixa compacta com comandos secundários em menu suspenso.
- Android: navegação inferior em larguras compactas e `NavigationRail` em layouts a partir de 720 dp. A biblioteca usa grade adaptável; o menu do leitor mantém os comandos secundários em “Mais opções”.
- Android e desktop: a leitura dividida só aparece quando a janela oferece pelo menos 480 dp por publicação, mais o divisor central de 6 dp (mínimo de 966 dp de largura e 480 dp de altura). Abaixo disso, a segunda sessão permanece aberta em uma aba e volta a aparecer quando houver espaço.
- No desktop, o divisor inicia em 50/50 e respeita os limites de 35/65 a 65/35, além da largura mínima dinâmica de cada painel. No Android, os dois painéis usam 50/50 nesta etapa.
- Os pontos de quebra usam a área efetivamente disponível, portanto podem mudar com rotação, janela dividida, redimensionamento e dispositivos dobráveis.

## Gestão de memória e preservação de sessão

- O JCEF só inicializa quando o primeiro livro é aberto.
- A Biblioteca e as Configurações não iniciam o motor de leitura se nenhuma sessão estiver aberta.
- Uma sessão cria o navegador na primeira exibição.
- Abas já visitadas permanecem vivas em segundo plano para preservar página e estado JavaScript durante a execução.
- Até duas sessões podem ser mostradas simultaneamente em telas com largura suficiente.
- Cada navegador já inicializado consome memória; não existe promessa de consumo constante com várias sessões vivas.

A otimização da ponte reduz inspeções DOM repetidas e suspende os timers de estado em sessões ocultas. Isso não suspende automaticamente os processos internos do AnyFlip. A fluidez precisa ser medida no computador/dispositivo real, comparando uma sessão e sessões simultâneas.

## Limites

- A restauração entre reinícios depende de o contador/campo de página do AnyFlip ser reconhecível e aceitar a página solicitada.
- O conteúdo de cada publicação é externo e pode variar por template ou atualização do serviço.
- Busca interna e zoom são responsabilidade do AnyFlip; o TLivros não oferece fallback textual próprio.
- A ponte e as interfaces ainda precisam de validação funcional manual nas dez publicações e nos diferentes tamanhos de tela.

## Arquitetura compartilhada: Compose Multiplatform + MVVM

A etapa atual habilitou Compose Multiplatform em `shared` e iniciou a migração da camada de apresentação para `commonMain`. Já estão compartilhados:

- `ui/theme/TormentaTheme`: paleta Material 3 clara/escura usada no Android e Desktop.
- `ui/components/LibraryControls`: campo de pesquisa e filtros de categoria da Biblioteca.
- `presentation/library/LibraryViewModel`: recebe o catálogo no construtor e centraliza em `StateFlow` o catálogo legível, pesquisa, categoria, categorias disponíveis e resultados filtrados.
- `presentation/navigation/AppDestination`: destinos Biblioteca, Leitor e Configurações.
- Modelos, políticas, catálogo e contratos existentes.

As telas completas e a orquestração das sessões ainda permanecem nos módulos de plataforma. Isso é intencional nesta etapa: ambas as interfaces usam o mesmo tema, controles de Biblioteca, estado de pesquisa e destinos, mas ainda não dependem de um host de navegador comum.

### Estrutura física e organização-alvo

```text
src/
├── build.gradle.kts                  # projeto Gradle :shared
├── commonMain/
│   ├── data/
│   ├── domain/
│   ├── presentation/
│   └── ui/
├── commonTest/
├── androidApp/                       # projeto Gradle :androidApp
│   ├── build.gradle.kts
│   └── src/main/                     # Activity, WebView, APIs Android
└── desktop/                          # projeto Gradle :desktop
    ├── build.gradle.kts
    └── src/desktopMain/              # Window, JCEF, SwingPanel
```

O `commonMain` é um source set do módulo `:shared`, não um quarto módulo Gradle. Android e Desktop são projetos Gradle próprios, agrupados ao lado dele dentro de `src/`.

### Responsabilidades por camada

- **Domain:** modelos e regras independentes de UI e plataforma. Não conhece Compose, Activity, Context, AWT, Swing, JCEF ou WebView.
- **Data:** contratos de repositório ficam no código comum; implementações usam abstrações comuns quando possível e ficam em Android/Desktop quando dependem de armazenamento ou APIs nativas.
- **Presentation (MVVM):** ViewModels de tela recebem dependências por construtor, expõem um único `StateFlow<UiState>` e recebem ações por métodos. Não guardam `Context`, `Activity`, `WebView`, `CefBrowser` nem componentes visuais.
- **UI:** composables comuns renderizam estado e enviam ações aos ViewModels. Layouts usam as mesmas regras de conteúdo, adaptando navegação, densidade e disposição à largura/altura disponíveis.
- **Platform adapters:** cada aplicativo fornece o leitor dentro de um slot de UI: WebView por `AndroidView` no Android ou JCEF por `SwingPanel` no Desktop. Também fornece persistência e ciclo de vida próprios.

### Padrão de estado

A direção dos dados deve ser unidirecional: `ViewModel -> StateFlow<UiState> -> Composable`; interações retornam como chamadas de ação ao ViewModel. Repositórios são a fonte de dados e não devem ser acessados diretamente pelos composables. O estado que depende do ciclo de vida do navegador continua sendo observado pelo adaptador da plataforma e convertido para modelos comuns antes de chegar à UI.

### Plano de migração

1. **Fundação compartilhada (esta etapa):** habilitar Compose no módulo `shared`, centralizar tema, destinos, controles comuns e o ViewModel da Biblioteca com catálogo e resultados derivados.
2. **Biblioteca:** mover progressivamente o layout, cartões e filtros para uma única `LibraryScreen` comum; deixar carregamento de capas/fontes como recursos compartilhados ou adaptadores.
3. **Shell do leitor:** mover abas, barra de comandos, painel de anotações e regras de leitura dividida. O conteúdo do flipbook permanece injetado pelo host nativo.
4. **ViewModels de sessão e configurações:** tirar a orquestração de estado de `TormentaAndroidApp`, `TormentaApp` e `Main.kt`, injetando contratos de repositórios compartilhados.
5. **Limpeza:** apagar versões duplicadas apenas depois que Android e Desktop compilarem e passarem a mesma matriz de testes.

A etapa 1 não migra as telas inteiras. O objetivo é reduzir duplicação real e validar o caminho de dependências antes de mover centenas de linhas de UI de uma vez. O `kotlinx-coroutines-swing` é necessário no source set JVM para oferecer o dispatcher Main esperado por `viewModelScope` no Desktop.

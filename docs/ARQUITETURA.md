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
- `commonMain/ui`: tema, Biblioteca, moldura visual do leitor, Configurações e componentes compartilhados de navegação.

O módulo é Kotlin Multiplatform, com destinos JVM e Android. A Biblioteca, a moldura visual do leitor e a tela de Configurações são compartilhadas. Modelos, políticas de navegação e regras de transição das sessões também ficam no código comum. A composição raiz da aplicação, a persistência em arquivos e os ciclos de vida dos navegadores continuam nos módulos de plataforma.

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

Contém as telas Compose Desktop. A UI recebe estado e callbacks; não inicializa diretamente o JCEF nem grava arquivos. A moldura compartilhada `SharedReaderChrome` apresenta abas e comandos do aplicativo. O Desktop injeta o conteúdo JCEF/SwingPanel na área de leitura e fornece o comportamento de maximização da janela.

### `Main.kt`

Coordena sessão, configurações, janela, modo foco, tela cheia, atalhos e visibilidade das sessões. `Esc` e `F11` são interceptados no nível AWT para funcionar mesmo quando o foco do teclado está dentro do JCEF.

## Módulo Gradle `:androidApp` (pasta física `src/androidApp/`)

O aplicativo Android é um módulo separado com `com.android.application`, Compose e AndroidX WebKit:

- `MainActivity`: ponto de entrada e ciclo de vida da Activity.
- `TormentaAndroidApp`: composição da aplicação, navegação, estado das sessões e configurações; usa a moldura comum `SharedReaderChrome` no leitor.
- `AndroidReaderManager`: mantém uma WebView por sessão e configura a ponte segura por origem.
- `AndroidRepositories`: persistência local JSON de sessão, preferências, favoritos e anotações.

O Android usa WebView, não JCEF. A comunicação JavaScript usa `WebViewCompat.addWebMessageListener`, limitada à origem HTTPS do leitor AnyFlip e às mensagens aceitas pelo listener. Navegações principais externas à publicação atual são bloqueadas.

## Contrato compartilhado e paridade

O módulo `shared` fornece catálogo, livros, configurações, abas, sessões, favoritos, anotações, tema, Biblioteca, Configurações, regras de navegação e moldura visual do leitor. Android e Desktop compartilham destinos e políticas; o Desktop mantém a sidebar nativa, enquanto o Android usa os componentes comuns de barra inferior e trilho lateral. As duas plataformas usam hosts e motores de navegador próprios:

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

A camada compartilhável de apresentação está centralizada em `commonMain` para as telas e regras já extraídas. Permanecem nos hosts apenas a composição de estado ligada aos adaptadores nativos e o ciclo de vida das plataformas. Estão compartilhados:

- `ui/theme/TormentaTheme`: paleta Material 3 clara/escura usada no Android e Desktop.
- `ui/components/LibraryControls`: campo de pesquisa e filtros de categoria da Biblioteca.
- `presentation/library/LibraryViewModel`: recebe o catálogo no construtor e centraliza em `StateFlow` o catálogo legível, pesquisa, categoria, categorias disponíveis e resultados filtrados.
- `presentation/navigation/AppDestination`: destinos Biblioteca, Leitor e Configurações.
- `ui/library/SharedLibraryScreen`: tela adaptativa da Biblioteca, cartões, capas, pesquisa, filtros e detalhes.
- `ui/reader/SharedReaderChrome`: abas do leitor, status da publicação, comandos do aplicativo, painel de sessão e anotações.
- Modelos, políticas, catálogo e contratos existentes.

A Biblioteca utiliza uma única implementação Compose em `commonMain`: layout adaptativo, cabeçalho, pesquisa, filtros, cartões, capas substitutas e diálogo de detalhes. Em celulares estreitos, os cartões usam uma apresentação compacta com duas colunas e uma ação principal; em tablets e Desktop, mantêm as duas ações separadas.

A moldura visual do leitor também passou para `ui/reader/SharedReaderChrome`: abas, indicação da página, comandos do aplicativo, seleção do segundo livro, modo foco, modo de janela/tela cheia e painéis de anotação. Android e Desktop fornecem os dados e callbacks. O conteúdo da publicação continua sendo nativo: WebView no Android e JCEF/SwingPanel no Desktop. `ReaderSessionReducer` centraliza as transições puras das abas; os pontos de entrada ainda coordenam persistência, callbacks do navegador e ciclo de vida de cada plataforma.

As capas e a identidade visual têm origem em `commonMain/resources/assets`. O módulo `:shared` não empacota essa pasta como recurso JVM/Android: o aplicativo Android a adiciona ao `assets` uma única vez, enquanto o Desktop sincroniza os arquivos para seu classpath. Isso evita entradas duplicadas no APK e mantém uma fonte de imagens compartilhada.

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
- **Presentation (MVVM):** o `LibraryViewModel` compartilhado recebe o catálogo no construtor e expõe estado por `StateFlow`. A coordenação atual das sessões ainda fica nos pontos de entrada de Android/Desktop, usando `ReaderSessionReducer` para as transições comuns. Nenhum ViewModel comum guarda `Context`, `Activity`, `WebView`, `CefBrowser` nem componentes visuais.
- **UI:** composables comuns renderizam estado e enviam ações aos ViewModels. Layouts usam as mesmas regras de conteúdo, adaptando navegação, densidade e disposição à largura/altura disponíveis.
- **Platform adapters:** cada aplicativo fornece o leitor dentro de um slot de UI: WebView por `AndroidView` no Android ou JCEF por `SwingPanel` no Desktop. Também fornece persistência e ciclo de vida próprios.

### Padrão de estado

A direção dos dados deve ser unidirecional: `ViewModel -> StateFlow<UiState> -> Composable`; interações retornam como chamadas de ação ao ViewModel. Repositórios são a fonte de dados e não devem ser acessados diretamente pelos composables. O estado que depende do ciclo de vida do navegador continua sendo observado pelo adaptador da plataforma e convertido para modelos comuns antes de chegar à UI.

### Situação da migração

1. **Fundação compartilhada — concluída:** Compose Multiplatform, tema, modelos, contratos, destinos, políticas e controles comuns.
2. **Biblioteca — concluída:** layout adaptativo, cabeçalho, cartões, filtros, capas e detalhes em `commonMain`, com carregamento de imagens fornecido pelos adaptadores.
3. **Moldura do leitor — concluída:** abas, status, comandos do aplicativo, seleção de segundo livro, modo foco, modo de janela/tela cheia e anotações em `SharedReaderChrome`. WebView e JCEF continuam nativos.
4. **Configurações, navegação e transições de sessão — concluídas:** `SharedSettingsScreen`, `AppDestination`, `AppNavigationPolicy` e `ReaderSessionReducer` são comuns. Android e Desktop mantêm a persistência e a coordenação dos callbacks de seus leitores.
5. **Acabamento adaptativo — concluído:** pontos de quebra, tipografia, biblioteca mobile, barra compacta do leitor e configurações responsivas revisados.
6. **Auditoria final — nesta entrega:** removidas cópias idênticas do catálogo e de um teste, além de imagens redundantes em `composeResources` quando coincidem byte a byte com a origem comum; documentação alinhada à estrutura efetiva.

A migração preserva uma fronteira explícita: `commonMain` contém regras puras e UI reutilizável; os pontos de entrada continuam responsáveis por ciclo de vida, armazenamento em arquivos e eventos dos motores de navegador. Não existe ainda um `ReaderSessionViewModel` compartilhado: o estado de composição da sessão é mantido nos hosts Android/Desktop, enquanto as transições são decididas pelo reducer comum. Essa separação evita mover `Context`, `Activity`, `WebView`, `CefBrowser`, AWT ou Swing para o código comum. O `kotlinx-coroutines-swing` continua necessário no source set JVM para o dispatcher Main esperado por `viewModelScope` no Desktop.

## Etapa 4 — navegação, configurações e sessões compartilhadas

- `AppNavigationPolicy` centraliza o destino inicial e o retorno à Biblioteca após o fechamento da última aba.
- `AppDestination` fornece rótulos e chaves de ícone comuns às plataformas.
- `SharedAppNavigationBar` e `SharedAppNavigationRail` fornecem os componentes Android a partir dos mesmos destinos. A barra lateral Desktop mantém sua apresentação nativa, mas usa o catálogo comum de destinos.
- `SharedSettingsScreen` concentra a interface e o fluxo de confirmação das preferências; Android e Desktop continuam responsáveis por salvar as configurações e executar a limpeza da sessão pelos próprios repositórios.
- `ReaderSessionReducer` concentra as regras puras de restauração, abertura, duplicação, ativação, divisão e fechamento de abas. Os IDs continuam sendo criados pelas plataformas; os motores WebView/JCEF e seus estados de carregamento continuam nativos.
- Os testes de `commonTest` verificam a consistência das transições de sessão e da navegação.

A política de anúncios, os adaptadores de navegador e a ponte JavaScript permanecem fora desta camada. A auditoria final não altera esses componentes.

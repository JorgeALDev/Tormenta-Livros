# Arquitetura

## Módulo `shared`

Contém o código independente de plataforma, sem dependência de AWT, Swing, Compose Desktop, JCEF ou Android UI:

- `domain/model`: `Book`, `AppSettings`, estado de abas/sessão, snapshots do leitor, favoritos e anotações locais.
- `domain/repository`: contratos dos repositórios.
- `domain/service`: regras independentes de plataforma, incluindo `DiceRoller`.
- `data/local/CatalogoInicial`: catálogo único consumido por Desktop e Android.

Esse módulo é Kotlin Multiplatform, com destinos JVM e Android. Regras de domínio, catálogo e contratos de sessão são compartilhados; a apresentação e a renderização do leitor continuam específicas de cada plataforma.

## Módulo `desktop`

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

## Módulo `androidApp`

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

Os comandos que pertencem à publicação — virar páginas, ir a uma página, busca interna, zoom, ajuste, miniaturas, sumário, favoritos e outros controles oferecidos pelo publicador — permanecem na barra nativa do AnyFlip. O Tormenta Livros não cria controles duplicados para essas operações e não oculta a identificação, os controles nativos ou a publicidade do serviço.

A ponte compartilhada tem escopo limitado:

1. lê o indicador de página quando ele está disponível;
2. detecta o campo de página necessário para restaurar uma posição salva;
3. publica um snapshot simples para o estado da sessão;
4. restaura a página salva quando o leitor disponibiliza essa capacidade.

Não são enviados comandos de zoom, pesquisa, virar página, sumário, miniaturas ou favoritos nativos. Favoritos e anotações locais são recursos próprios do Tormenta Livros e permanecem associados ao livro e ao número da página.

## Layout adaptável

- Desktop: sidebar compacta em janelas menores, catálogo em grade adaptável, abas roláveis e menu de aplicativo em uma faixa separada. A leitura dividida só exibe dois painéis quando a largura útil alcança 1180 dp; em janelas menores, um painel fica visível e a segunda sessão permanece aberta.
- Android: navegação inferior em larguras compactas e `NavigationRail` em layouts a partir de 720 dp. A biblioteca usa grade adaptável. A leitura dividida só aparece quando o conteúdo do leitor tem pelo menos 840 dp de largura útil; abaixo disso, uma sessão fica visível por vez.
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

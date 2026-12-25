# Tormenta Livros 1.2.0 — paridade Desktop e Android

## Organização dos recursos

- O AnyFlip permanece responsável por seus controles de leitura nativos.
- A barra duplicada de navegação, zoom, busca e demais ferramentas foi removida do aplicativo.
- O menu TLivros mantém funções próprias: sessões/abas, duplicação, leitura dividida, favoritos e anotações locais, modo foco, tela cheia, biblioteca, configurações e informações.
- Favoritos e anotações locais continuam associados ao livro e à página e são independentes das ferramentas nativas da publicação.

## Arquitetura multiplataforma

- Catálogo, modelos de sessão, configurações e dados pessoais usam os contratos compartilhados de `shared`.
- Windows continua usando Compose Desktop + JCEF.
- Android continua usando Compose + WebView.
- As plataformas compartilham recursos e regras, mas usam layouts adaptados ao tamanho e à interação de cada dispositivo.

## Responsividade

- Windows: sidebar compacta em janelas estreitas, abas roláveis e leitura dividida a partir de 1180 dp.
- Android: navegação inferior ou `NavigationRail` conforme a largura, grade adaptável e leitura dividida a partir de 840 dp no conteúdo do leitor.
- Janelas menores ocultam temporariamente o segundo painel sem fechar a sessão correspondente.

## Ponte AnyFlip

- A ponte publica estado de página e restaura a página salva, sem reimplementar os controles de leitura.
- Inspeções completas do DOM são limitadas e timers da ponte são suspensos em sessões ocultas.
- Controles, identificação e publicidade nativos do AnyFlip não são removidos ou bloqueados.

## Validação

A compilação integrada e os testes de plataforma ainda precisam ser executados no ambiente Windows/Android Studio do projeto. A matriz de testes manuais de cada publicação e de cada dimensão de tela permanece necessária. Este registro não declara que os dez leitores foram testados ao vivo ou que o FPS foi medido.

# Evolução da experiência de leitura

## Princípio central

O Tormenta Livros é uma estação de consulta multitarefa. Trocar de aba, alternar entre Biblioteca e Leitor ou alterar o número de painéis não pode reiniciar um livro que continua aberto.

A prioridade é preservar o estado de cada sessão. A otimização de memória deve ser feita sem fechar automaticamente o navegador do usuário.

## Abas e sessões

- Cada aba tem um identificador de sessão próprio, independente do `bookId`.
- O mesmo livro pode ser aberto em mais de uma sessão, cada uma com sua posição e estado independentes.
- Cada sessão cria seu `CefBrowser` na primeira vez em que é exibida.
- Depois de criada, a instância continua viva quando a sessão fica em segundo plano.
- Fechar uma aba encerra apenas o navegador daquela sessão.
- Encerrar o aplicativo fecha todas as instâncias e grava os endereços conhecidos.

A URL principal geralmente não muda quando uma página do flipbook é virada. Por isso, não é possível reconstruir com garantia a posição interna do JavaScript depois de destruir o navegador. A implementação atual evita essa perda preservando o navegador em memória.

## Memória e desempenho

- O `CefApp` só é inicializado quando o primeiro livro é aberto.
- Abas restauradas são registradas, mas navegadores só são criados quando a sessão aparece pela primeira vez.
- Uma sessão já carregada continua viva enquanto estiver inativa.
- A biblioteca e as configurações não carregam o motor JCEF se nenhuma sessão foi aberta.
- O limite atual é de duas publicações visíveis ao mesmo tempo; o número de abas abertas não tem limite artificial.
- A RAM cresce conforme mais sessões de navegador são abertas. Não há promessa de consumo constante com quantidade ilimitada de páginas vivas.

A próxima otimização será medir o consumo real com 1, 2, 4 e 8 sessões abertas. Nenhuma otimização poderá descartar a página de leitura sem um método confiável de restaurar o estado interno.

## Leitura dividida

A leitura dividida permite duas sessões lado a lado somente quando a janela oferece 480 dp por livro, mais o divisor (mínimo de 966 dp de largura e 480 dp de altura). Em janelas menores, a segunda sessão permanece aberta como aba, mas não ocupa um painel estreito. O mesmo livro pode ocupar os dois painéis por meio de sessões separadas.

No desktop, o divisor inicia em 50/50 e é limitado a 35/65–65/35, respeitando também a largura mínima de cada painel. No Android, a divisão disponível em telas suficientemente largas é 50/50 nesta etapa.

A arquitetura deve permitir ampliar a grade para três ou quatro painéis depois de validar consumo, estabilidade e legibilidade em monitores grandes. A implementação atual limita a duas vistas simultâneas; não limita quantas abas podem continuar abertas.

## Interface e controles

O AnyFlip mantém a barra nativa de leitura. A interface do Tormenta Livros mantém abas, sessões, duplicação, escolha do segundo painel, leitura dividida, favoritos e anotações locais, modo foco e tela cheia da aplicação.

## Tela cheia e modo foco

- A janela principal é a única responsável pela tela cheia.
- `F11` alterna a tela cheia.
- `Esc` sai primeiro da tela cheia; se ela não estiver ativa, sai do modo foco.
- O cabeçalho mantém um comando visível para sair da tela cheia.
- Solicitações de tela cheia originadas pelo documento são revertidas.
- O modo foco oculta a barra lateral, mas mantém as abas e os comandos do leitor.

## Limpeza do leitor

Filtros de publicidade e limpeza visual de controles do AnyFlip não fazem parte da integração atual. A navegação principal para fora da publicação atual continua restrita pela política de navegação do aplicativo; esse bloqueio é separado dos controles de leitura nativos.

## Preparação Android

Modelos, catálogo, contratos e regras independentes de plataforma permanecem em `src/commonMain`. A interface e o navegador são específicos de cada plataforma: Compose Desktop/JCEF no Windows e Compose Android/WebView na futura aplicação Android.

## Métricas manuais a coletar

- tamanho do instalador EXE/MSI;
- tamanho do runtime Java e dos binários JCEF;
- espaço usado pelo cache e perfil Chromium;
- RAM do processo principal e dos renderizadores com 1, 2, 4 e 8 sessões abertas;
- tempo de abertura inicial e troca entre abas já carregadas;
- persistência da posição de leitura ao alternar entre abas e painéis;
- restauração da sessão depois de fechar e reabrir o aplicativo.

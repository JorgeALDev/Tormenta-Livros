# Correções do leitor — etapa 2

## Correção após validação visual da etapa 1

### Menu "Mais opções"

- Substituídos os `DropdownMenu` por um painel expansível dentro do cabeçalho, tanto no Desktop quanto no Android.
- O painel passa a ocupar espaço real no layout e empurra a área do leitor para baixo enquanto está aberto.
- A alteração evita depender de popups flutuantes que podem ficar atrás da superfície nativa do JCEF/Swing no Desktop.
- Os comandos `Duplicar sessão` e `Escolher segundo livro` permanecem disponíveis no painel.
- `Escolher segundo livro` continua habilitado somente quando existe outra sessão aberta e a largura permite a divisão.
- O painel usa duas colunas e rolagem vertical limitada para não criar um menu excessivamente alto.

## Publicações AnyFlip desktop e mobile

A documentação oficial da AnyFlip confirma:

- É possível gerar uma edição mobile separada da publicação.
- A publicação pode abrir uma página específica pelo parâmetro `pageIndex` na URL.

O projeto já salva `lastPage` em `SavedBrowserTab` e já possui uma ponte JavaScript que consulta a página atual e solicita a restauração por meio do controle nativo do AnyFlip. Isso fornece uma base para alternar entre URLs desktop/mobile sem perder a página.

Ainda não foi adicionada seleção automática de URL mobile. O catálogo atual possui apenas `readerUrl`, compartilhado pelas duas plataformas. Antes de ativar a rota mobile para cada livro, é necessário confirmar que a respectiva publicação tem a edição mobile publicada e que sua paginação corresponde à edição desktop. Na verificação externa, o endereço mobile do Guia de Deuses Menores respondeu, enquanto os outros endereços testados não puderam ser confirmados pela ferramenta de navegação; uma falha de leitura não prova que a edição esteja ausente.

Referências oficiais: [recursos do leitor e parâmetro `pageIndex`](https://client.anyflip.com/manual/flip-book-features.html), [publicação online e criação de versão mobile](https://client.anyflip.com/manual/upload-online.html) e [saída local HTML/mobile](https://client.anyflip.com/manual/publish-to-local-standard-output.html).

## Contêiner vazio de anúncio

A captura do usuário mostra um retângulo vazio com botão de fechar dentro da área da publicação. O código atual bloqueia serviços publicitários conhecidos e remove elementos DOM que possuam identificação explícita de anúncio, mas não consegue garantir que remova um contêiner pai genérico ou um slot criado em frame de outra origem.

O seletor desse contêiner ainda não foi identificado no DOM real. Não foi adicionado um seletor genérico por dimensões/posição porque isso poderia ocultar partes legítimas da publicação. A correção deve ser feita após obter a identificação real do elemento no runtime.

## Arquitetura compartilhada

- O módulo `shared` compartilha modelos, políticas de layout, comandos, dados de sessão e a ponte JavaScript.
- A interface visual continua duplicada em `ReaderAppMenu` (Desktop) e `AndroidReaderAppMenu` (Android).
- Portanto, alterações visuais precisam ser aplicadas nas duas telas atualmente. O projeto ainda não tem uma camada Compose UI compartilhada em `commonMain`.
- Uma futura refatoração pode mover o cabeçalho e o painel de comandos para Compose Multiplatform compartilhado, mantendo os hosts de navegador específicos (`SwingPanel` no Desktop e `AndroidView` no Android).

## Validação

- As alterações foram aplicadas nas duas interfaces.
- A compilação Gradle completa não foi executada neste ambiente, pois a distribuição necessária não está disponível no cache e não há acesso de rede para baixá-la.
- A interface precisa ser validada no Windows e no Android, especialmente abertura/fechamento do painel e execução de `Duplicar sessão` / `Escolher segundo livro`.

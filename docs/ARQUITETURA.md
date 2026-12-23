# Arquitetura

## Separação por responsabilidade

### `domain`
Contém os modelos, contratos de repositórios e serviços independentes de interface e navegador.

- `Book`: publicação cadastrada.
- `SavedBrowserTab` / `SavedSession`: estado de leitura e sessão.
- `TableState` / `InitiativeEntry`: ferramentas locais para a mesa, incluindo rodada e turno ativo.
- `DiceRoller`: parser e execução de expressões de dados, sem dependência de Compose.

### `data/local`
Implementa os contratos com JSON no diretório de dados do usuário. O catálogo inicial fica separado em `CatalogoInicial.kt`; ele é carregado somente quando `books.json` ainda não existe ou está vazio.

### `browser`
Isola toda dependência de JCEF:
- `BrowserManager`: inicializa o Chromium e administra as instâncias por aba.
- `NavigationPolicy`: valida o caminho interno permitido de cada livro.
- `AdCleaner`: contém os filtros e o JavaScript adaptados do aplicativo Android.

Uma aba não compartilha o `CefBrowser` de outra. O `CefApp` global é compartilhado, enquanto cada aba tem um `CefClient` e `CefBrowser` próprios. As interfaces de navegador permanecem montadas no `CardLayout` para evitar recriação ao alternar de guia.

### `ui`
Contém as telas Compose. A UI chama callbacks do ponto de entrada; não instancia `CefApp`, não escreve arquivos e não conhece regras de URL.

## Persistência

Os repositórios escrevem em arquivos temporários antes de substituir o JSON principal. O perfil Chromium fica persistente para reutilizar cookies e armazenamento local do leitor.

O URL atual não necessariamente muda quando o usuário vira a página de um flipbook. A posição de leitura após reiniciar depende também do mecanismo de persistência do próprio site. A troca entre abas na mesma execução mantém o `CefBrowser` vivo e, por isso, conserva seu estado de navegação em memória.

## Extensibilidade

Para adicionar outro tipo de repositório:
1. Defina o contrato em `domain/repository`.
2. Defina o modelo independente em `domain/model`.
3. Crie a implementação em `data/local` (ou outra fonte de dados).
4. Passe callbacks e estado para a UI; não coloque persistência nas telas.

Para adicionar outro recurso de mesa, mantenha as regras de negócio em `domain/service`, atualize o modelo persistido com valores padrão para compatibilidade e crie a tela correspondente em `ui`.

## Limites conhecidos

- A API `CefBrowser.find()` pesquisa o conteúdo textual que o Chromium consegue indexar na página. Não executa OCR e não garante encontrar palavras desenhadas em imagens/canvas.
- O JavaScript de limpeza foi escrito para a estrutura de página observada no leitor usado pelo app Android. Como o HTML é controlado por terceiros, seus seletores podem precisar de manutenção.
- A política de navegação é aplicada à navegação principal e pop-ups. Recursos de imagem, scripts e fontes do leitor continuam carregando de seus próprios domínios, exceto os domínios de anúncios listados.

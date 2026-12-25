# Correções do leitor — etapa 3

## Correções aplicadas

### Ação "Ir à página" nas anotações

- Removido o botão das listas de anotações no Desktop e no Android.
- Mantidas as funções de consultar e excluir anotações.
- Removidos os callbacks que existiam exclusivamente para esse botão.
- A restauração automática da última página salva continua preservada nos gerenciadores dos leitores; esta alteração não remove essa função.

### Janela do Windows: maximizar/restaurar em vez de fullscreen nativo

- A ação do menu do Desktop agora alterna entre `WindowPlacement.Maximized` e `WindowPlacement.Floating`.
- O atalho F11 utiliza a mesma alternância.
- O rótulo muda entre "Maximizar janela" e "Restaurar janela" conforme o estado observado da janela, inclusive quando o usuário usa os botões nativos do Windows.
- Escape restaura a janela somente quando a maximização foi acionada pelo comando do aplicativo; fora disso, continua dedicado ao Modo foco.
- O Desktop deixa de solicitar `WindowPlacement.Fullscreen`, evitando o modo de tela cheia nativo que apresentava comportamento ruim ao alternar de aplicativo/capturar a tela.
- A janela mantém suas decorações nativas. Para uma experiência sem barra de título será necessário um trabalho separado com janela borderless e controles nativos substitutos.
- O Android mantém seu modo imersivo próprio, sem alteração.

## Contêiner vazio de anúncio

Não foi alterado nesta etapa. A captura permite localizar o retângulo, mas não identifica o seletor DOM, o frame ou a origem que o cria. `ReaderAdPolicy` continua bloqueando serviços publicitários conhecidos e removendo elementos com metadados/identificadores de anúncio reconhecíveis. Remover por tamanho ou posição poderia ocultar elementos reais da publicação. Para concluir essa correção é necessário inspecionar o DOM da publicação em execução, inclusive frames internos.

## Arquitetura: situação e direção

O projeto já possui `src/commonMain`, mas esse source set contém apenas código multiplataforma sem Compose UI: modelos, contratos, políticas, catálogo e a ponte JavaScript.

As interfaces continuam separadas:

- Desktop: `src/desktop/src/desktopMain/.../TormentaApp.kt` com Compose Desktop, JCEF e `SwingPanel`.
- Android: `src/androidApp/src/main/.../TormentaAndroidApp.kt` com Compose Android, WebView e `AndroidView`.

Direção recomendada para uma próxima etapa arquitetural:

1. Habilitar Compose Multiplatform no módulo `shared` e adicionar dependências de Compose compatíveis em `commonMain`.
2. Migrar primeiro o tema, componentes visuais, abas, cabeçalho do leitor, menu de comandos e cartões da biblioteca para `src/commonMain`.
3. Manter a área de publicação como um slot composable fornecido pela plataforma: `SwingPanel`/JCEF no Desktop e `AndroidView`/WebView no Android.
4. Manter `Window`, ciclo de vida Activity, persistência e integrações com navegador nativas nos módulos de plataforma.
5. Fazer a migração por componentes, removendo as implementações duplicadas somente depois de compilar e testar as duas plataformas.

A migração de UI compartilhada não foi iniciada nesta etapa porque a distribuição Gradle necessária não está disponível neste ambiente. Alterar plugins e dependências do módulo compartilhado sem conseguir executar a compilação dos dois targets seria um risco desnecessário para o projeto.

## Validação

- Verificação estática: os callbacks exclusivos de "Ir à página" foram removidos das duas telas.
- Verificação estática: o Desktop não solicita mais `WindowPlacement.Fullscreen`.
- Verificação estática: a ação de janela do Desktop usa somente `Maximized` e `Floating`.
- Compilação Gradle e testes de interface reais: pendentes; o ambiente não possui a distribuição Gradle 9.5.0 em cache e não conseguiu baixá-la.
- Contêiner de anúncio: pendente de inspeção do DOM em execução.

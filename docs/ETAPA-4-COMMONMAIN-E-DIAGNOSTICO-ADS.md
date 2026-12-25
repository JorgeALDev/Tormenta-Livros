# Etapa 4 — commonMain, MVVM e diagnóstico do espaço publicitário

## Escopo desta etapa

Esta etapa parte do pacote `Tormenta-Livros-Correcao-Etapa-3.zip` e preserva o pacote anterior. As mudanças foram feitas em uma cópia de trabalho.

### Diagnóstico AnyFlip

- `ReaderAdPolicy` passou para a versão 6.
- A política não usa mais a proteção genérica do ancestral `.flipbook` como bloqueio antecipado para qualquer elemento. Um elemento dentro do flipbook ainda pode ser removido quando se identifica explicitamente como publicidade, desde que não seja página, ferramenta nativa ou marca da plataforma.
- Elementos sem identificação publicitária não são removidos por posição, cor ou dimensão.
- Foi adicionado diagnóstico limitado da região inferior do viewport. Ele procura candidatos com iframe, identidade explícita de anúncio, controle de fechar próximo ou posicionamento fixo/aderente centralizado.
- O diagnóstico envia `url`, viewport, seletor/caminho de ancestrais, dimensões, posição CSS, z-index, background, texto reduzido e URL de iframe pelo canal já existente da ponte.
- A inspeção é limitada a até 12 candidatos e sofre limitação de frequência para não percorrer o DOM a cada mutação.
- Android registra as mensagens com a tag `TormentaAds` no Logcat; Desktop registra no console com o prefixo `[Tormenta Livros / AnyFlip / anúncios]`.

**Limite conhecido:** não foi possível executar JavaScript no navegador web de pesquisa nem acessar a rede do ambiente de build para inspecionar o DOM vivo da publicação. Portanto, o quadrado ainda não pode ser declarado removido. O diagnóstico runtime precisa revelar o seletor real antes de adicionar uma regra final específica.

### Base compartilhada

- Compose Multiplatform habilitado no módulo `shared`.
- Dependências Compose e ViewModel multiplataforma (`androidx.lifecycle:lifecycle-viewmodel-compose:2.11.1`) adicionadas em `commonMain`. A documentação atual do Android recomenda os artefatos `androidx.lifecycle` para Lifecycle 2.11.0 ou superior.
- `kotlinx-coroutines-swing` adicionado em `jvmMain` para o runtime do ViewModel no Desktop.
- Paleta Material 3 comum criada em `ui/theme/TormentaTheme.kt` e usada nos dois apps.
- Componentes comuns de busca e categorias criados em `ui/components/LibraryControls.kt` e usados pelos dois apps.
- `LibraryViewModel` e `LibraryUiState` criados em `presentation/library`, usados no Android e Desktop. O ViewModel recebe o catálogo no construtor e expõe categorias e resultados filtrados; as telas não mantêm cópias dessa regra.
- `AppDestination` moveu os destinos Biblioteca/Leitor/Configurações para o domínio comum.

As telas inteiras ainda não foram movidas para `commonMain`. WebView/AndroidView, JCEF/SwingPanel, ciclo de vida, janelas e persistência nativa continuam nos módulos próprios. A migração integral deve seguir o plano em `ARQUITETURA.md` e ser compilada a cada fase.

## Como coletar o diagnóstico

### Windows/Desktop

1. Abra a raiz do projeto no Android Studio.
2. Execute `:desktop:run` pelo Gradle.
3. Abra o livro em que aparece o retângulo vazio.
4. Procure no console por `[Tormenta Livros / AnyFlip / anúncios]`.
5. Copie as linhas de resumo e os candidatos e salve junto com o nome do livro.

### Android

No Logcat, filtre pela tag `TormentaAds` enquanto o livro estiver aberto. Também é possível usar:

```powershell
$adb = "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe"
& $adb logcat -s TormentaAds:I
```

## Validações

- `node --check` no JavaScript embutido em `ReaderAdPolicy.cleanupScript`.
- Testes unitários adicionados para a política de publicidade e o estado do `LibraryViewModel`.
- Revisão estática dos usos dos destinos, tema e controles compartilhados.
- Integridade do ZIP final.

A compilação Gradle e os testes Android/Desktop devem ser executados no ambiente do projeto, com o wrapper e as dependências disponíveis. Não declarar a etapa compilada até concluir essas verificações.

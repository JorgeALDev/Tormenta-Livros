# Reorganização da estrutura do projeto

## Pastas de código

Os três módulos Gradle foram agrupados fisicamente dentro de `src/`, preservando seus nomes e tarefas:

- `:shared` → pasta `src/`, com `commonMain/` e `commonTest/` como pastas irmãs do `build.gradle.kts` do módulo.
- `:androidApp` → pasta `src/androidApp/`.
- `:desktop` → pasta `src/desktop/`.

O `settings.gradle.kts` faz o mapeamento dos nomes Gradle para esses diretórios. Os comandos `:shared:*`, `:androidApp:*` e `:desktop:*` permanecem iguais.

## Scripts

Os utilitários Windows foram movidos para `scripts/windows/`. Os scripts temporários usados para coletar o projeto, diagnosticar o Gradle e limpar arquivos locais foram removidos do produto. O Gradle Wrapper continua na raiz.

## Arquivos removidos

- Scripts temporários `Preparar-Coleta-Tormenta*.ps1`, `Preparar-Pacote-Tormenta-Atual-v2.ps1` e `Limpar-Gerados-Tormenta.ps1`.
- `PACOTE_INFO.txt` e `diagnosticos-coleta/`, que pertenciam ao pacote de coleta, não ao aplicativo.
- `src/desktop/src/desktopMain/resources/assets/`, que era uma cópia exata dos recursos em `composeResources/files/assets/` e é recriada pela tarefa Gradle `syncDesktopAssets`.

Nenhum fonte de execução, configuração Gradle, identidade visual do aplicativo, licença, teste ou documentação funcional foi removido. Os arquivos `.ttf` e as imagens de capas não foram incluídos no pacote reorganizado; os arquivos originais devem permanecer na cópia de segurança local. A Biblioteca dispõe de substitutos textuais quando as capas não estão presentes.

## Diagnóstico de compilação recebido

A coleta feita no computador de desenvolvimento indicou que `:androidApp:assembleDebug` terminou com `BUILD SUCCESSFUL`. O Desktop falhou em `TormentaApp.kt` por uma referência antiga a `visibleBooks`; essa referência foi substituída por `libraryState.filteredBooks.size`, que já é calculado pelo `LibraryViewModel`.

A compilação não pôde ser repetida neste ambiente de edição porque o Gradle Wrapper não conseguiu resolver `services.gradle.org` para obter a distribuição Gradle 9.5.0. Portanto, o ajuste está aplicado e passou pelas verificações estáticas, mas a nova disposição dos módulos ainda precisa de uma compilação local no Windows.

# Recuperação dos assets — Etapa 5

As capas e fontes Noto foram restauradas a partir do ZIP de coleta original `Tormenta-Livros-Coleta-20261225-155914.zip`.

Fonte correta dos recursos Desktop:
`src/desktop/src/desktopMain/composeResources/files/assets/`

As capas ficam em `covers/` e as fontes em `fonts/`. A tarefa `syncDesktopAssets` em `src/desktop/build.gradle.kts` copia esses arquivos para `src/desktop/src/desktopMain/resources/assets/` antes do processamento dos recursos Desktop. Essa cópia é gerada; a pasta `composeResources/files/assets` é a fonte de verdade e não deve ser removida.

Foram restaurados os recursos originais, sem recompressão ou alteração das imagens/fontes.

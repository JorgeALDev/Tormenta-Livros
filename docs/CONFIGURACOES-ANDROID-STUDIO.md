# Configurações rápidas do Android Studio

Ao abrir o projeto e sincronizar o Gradle, duas configurações compartilhadas aparecem no seletor de execução do Android Studio.

| Configuração | Ação | Tarefa Gradle |
|---|---|---|
| Executar Tormenta Livros | Abre o aplicativo para teste | `:desktop:run` |
| Gerar instalador Windows (EXE) | Compila o instalador do Windows | `:desktop:packageExe` |

## Como usar

1. Abra a pasta raiz do projeto (a que contém `settings.gradle.kts`).
2. Aguarde a sincronização do Gradle.
3. No seletor de configurações ao lado do botão verde Run, selecione uma das duas opções.
4. Clique em Run.

A configuração de instalador deve ser executada em Windows com JDK 21 e WiX Toolset instalado.

Se as opções não aparecerem, execute **File → Sync Project with Gradle Files** e confira **Run → Edit Configurations**. Os arquivos compartilhados ficam em `.idea/runConfigurations`.

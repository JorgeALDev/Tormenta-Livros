# Instalação e remoção no Windows

## Gerar o instalador

1. Use um computador Windows de 64 bits com **JDK 21 completo**, incluindo `javac.exe` e `jpackage.exe`.
2. Configure esse JDK em **Settings → Build, Execution, Deployment → Build Tools → Gradle → Gradle JDK**.
3. Abra o projeto e sincronize o Gradle.
4. Execute `gerar-instalador-exe.bat` ou `gerar-instalador-msi.bat`.
5. Distribua o arquivo gerado em `desktop/build/compose/binaries/main/`.

Se aparecer `Failed to check JDK distribution: 'jpackage.exe' is missing`, o Gradle está usando um JBR/JRE sem ferramentas de desenvolvimento. Siga `docs/JDK-EMPACOTAMENTO-WINDOWS.md`. Não é necessário atualizar o Gradle para corrigir essa mensagem.

O projeto usa `jpackage` por meio do empacotamento nativo do Compose Desktop. O instalador inclui um runtime Java para que o usuário final não precise instalar o JDK. O primeiro uso do leitor requer internet para preparar os componentes nativos do JCEF.

O build do instalador deve ser feito no próprio Windows. O `jpackage` do JDK 21 exige WiX Toolset 3.0 ou posterior para criar pacotes Windows. Instale uma versão compatível do WiX e abra um novo terminal antes de gerar o instalador.

## Instalar e remover

A instalação é por usuário, cria atalho no Menu Iniciar e registra o aplicativo na lista de programas do Windows. A remoção é feita em **Configurações → Aplicativos → Aplicativos instalados → Tormenta Livros → Desinstalar**.

Os dados pessoais são preservados na desinstalação. Para uma remoção completa, exclua `%APPDATA%\TormentaLivros` depois de desinstalar.

## Atualizar

O `upgradeUuid` no `desktop/build.gradle.kts` identifica esta aplicação para atualizações do instalador Windows. Ele deve permanecer exatamente igual entre versões do mesmo aplicativo. O `packageVersion` é metadado do instalador e não é exibido nas telas do aplicativo.

## Limitações de distribuição

Os instaladores produzidos sem certificado de assinatura digital podem gerar avisos do Windows SmartScreen em computadores de outras pessoas. A assinatura Authenticode exige um certificado de code signing válido e deve ser configurada pelo responsável pela distribuição.

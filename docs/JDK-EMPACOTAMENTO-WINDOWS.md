# Empacotamento Windows: JDK e jpackage

## Por que esse requisito existe

O aplicativo pode ser executado pelo JBR que acompanha o Android Studio. A criação dos instaladores EXE/MSI é diferente: o Compose Desktop usa `jpackage` e `jlink`, ferramentas que precisam estar presentes em um JDK completo.

O projeto não exige que o Android Studio inteiro troque de Java. O Gradle pode continuar rodando no JBR; o projeto procura um JDK 21+ completo e configura esse caminho em `compose.desktop.application.javaHome`, que é a configuração oficial do Compose Desktop para escolher o JDK usado no empacotamento.

## Detecção automática

Ao sincronizar o Gradle, o projeto procura um JDK que contenha `bin/jpackage.exe`, `bin/javac.exe` e uma versão 21 ou superior. Os locais verificados incluem:

- `TORMENTA_JDK_HOME`, `JAVA_HOME` e `JDK_HOME`;
- `%USERPROFILE%\.jdks`;
- `%USERPROFILE%\.gradle\jdks`;
- instalações comuns no `%ProgramFiles%` e `%LOCALAPPDATA%`.

Se encontrar um JDK válido, o Compose Desktop o usa para `jpackage` e `jlink`, mesmo que a JVM do Gradle continue sendo `C:\Program Files\Android\Android Studio\jbr`.

## Gerar o instalador pelo Android Studio

1. Instale um JDK 21 completo. A opção **Download JDK** na configuração **Gradle JDK** do Android Studio é adequada; o projeto procura também em `%USERPROFILE%\.jdks`.
2. Sincronize o Gradle (File > Sync Project with Gradle Files).
3. Execute `:desktop:packageExe` ou `:desktop:packageMsi`.
4. No log, procure `JDK selecionado para empacotamento`. Esse caminho deve apontar para o JDK completo; não precisa ser o JBR.

Não é obrigatório mudar a Gradle JVM no Android Studio, desde que o JDK completo esteja em um dos locais detectados.

## Gerar pelo terminal

Na raiz do projeto:

- `gerar-instalador-exe.bat` — gera EXE;
- `gerar-instalador-msi.bat` — gera MSI.

Os scripts localizam o JDK, definem `JAVA_HOME` e passam também `-Dorg.gradle.java.home` explicitamente ao Gradle. Isso impede que uma configuração global antiga em `%USERPROFILE%\.gradle\gradle.properties` mantenha o build preso ao JBR.

## JDK em pasta personalizada

Defina `TORMENTA_JDK_HOME` com o caminho da pasta raiz do JDK (a pasta que contém `bin\java.exe`, `bin\javac.exe` e `bin\jpackage.exe`) e sincronize o Gradle novamente. Os scripts EXE/MSI também respeitam essa variável.

## Verificar manualmente

```powershell
$jdk = "$env:USERPROFILE\.jdks\<nome-da-pasta-do-jdk>"
Test-Path "$jdk\bin\java.exe"
Test-Path "$jdk\bin\javac.exe"
Test-Path "$jdk\bin\jpackage.exe"
```

Os três resultados devem ser `True`.

## Observação

`jpackage` é necessário apenas para gerar instaladores. A tarefa `:desktop:run` continua podendo usar o JBR do Android Studio. Atualizar a versão do Gradle não adiciona `jpackage` a uma distribuição Java que não o contém.

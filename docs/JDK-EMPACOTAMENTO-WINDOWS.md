# Empacotamento Windows: JDK e jpackage

## Por que é necessário um JDK completo

O aplicativo pode ser executado pelo JBR que acompanha o Android Studio. A criação de EXE/MSI usa `jpackage` e `jlink`, ferramentas de um JDK completo.

## Detecção automática

`src/desktop/build.gradle.kts` procura um JDK 21+ com `bin/jpackage` e `bin/javac`. Verifica, entre outros, estes caminhos:

- `TORMENTA_JDK_HOME`, `JAVA_HOME` e `JDK_HOME`;
- `%USERPROFILE%\.jdks`;
- `%USERPROFILE%\.gradle\jdks`;
- instalações comuns em `%ProgramFiles%` e `%LOCALAPPDATA%`.

Quando encontra um JDK válido, o Gradle configura `compose.desktop.application.javaHome` para o empacotamento. A JVM que executa o Gradle pode continuar sendo o JBR do Android Studio.

## Comandos

Na raiz do projeto:

```powershell
.\gradlew.bat :desktop:packageExe
.\gradlew.bat :desktop:packageMsi
```

O log informa `JDK selecionado para empacotamento`. Esse caminho deve apontar para o JDK completo.

## Caminho personalizado

Defina `TORMENTA_JDK_HOME` com a pasta raiz do JDK (aquela que contém `bin\java.exe`, `bin\javac.exe` e `bin\jpackage.exe`) e execute novamente a tarefa Gradle.

## Verificação manual

```powershell
$jdk = "$env:USERPROFILE\.gradle\jdks\<nome-da-pasta>"
Test-Path "$jdk\bin\java.exe"
Test-Path "$jdk\bin\javac.exe"
Test-Path "$jdk\bin\jpackage.exe"
```

Os três resultados devem ser `True`. A tarefa `:desktop:run` não exige `jpackage`; essa ferramenta é usada apenas pelo empacotamento.

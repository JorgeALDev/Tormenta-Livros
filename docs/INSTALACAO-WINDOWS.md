# Instalação e remoção no Windows

## Requisitos

- Windows 10 ou 11, 64 bits.
- JDK 21 completo, com `javac.exe` e `jpackage.exe`.
- WiX Toolset compatível para a criação do instalador.

O Compose Desktop inclui o runtime Java no instalador, portanto o usuário final não precisa instalar um JDK.

## Executar em desenvolvimento

Na raiz do projeto:

```powershell
.\gradlew.bat :desktop:run
```

## Gerar o instalador

```powershell
.\gradlew.bat :desktop:packageExe
```

Ou, para MSI:

```powershell
.\gradlew.bat :desktop:packageMsi
```

O Gradle procura automaticamente um JDK completo 21+ nos caminhos comuns, incluindo `%USERPROFILE%\.gradle\jdks`, `%USERPROFILE%\.jdks`, `JAVA_HOME` e `TORMENTA_JDK_HOME`. O caminho encontrado aparece no log como `JDK selecionado para empacotamento`.

Saídas:

- `src/desktop/build/compose/binaries/main/exe/`
- `src/desktop/build/compose/binaries/main/msi/`

O empacotamento deve ser executado no Windows. Se o Gradle não localizar `jpackage`, instale um JDK 21 completo e defina `TORMENTA_JDK_HOME` com a pasta raiz do JDK ou configure o JDK em Gradle JDK no Android Studio.

## Instalar, atualizar e remover

A instalação é por usuário e registra o aplicativo na lista de programas do Windows. A remoção é feita em **Configurações → Aplicativos → Aplicativos instalados → Tormenta Livros → Desinstalar**.

O `upgradeUuid` em `src/desktop/build.gradle.kts` identifica o mesmo aplicativo entre versões e não deve mudar em uma atualização. A versão do pacote deve ser incrementada antes de gerar uma nova versão instalável.

A desinstalação preserva os dados em `%APPDATA%\TormentaLivros`. Para uma remoção completa, exclua essa pasta depois de desinstalar.

Instaladores sem certificado de assinatura podem gerar avisos do Windows SmartScreen em outros computadores.

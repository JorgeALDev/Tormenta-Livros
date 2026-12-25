# Utilitários do Windows

Os scripts auxiliares ficam aqui para manter a raiz do projeto organizada. Execute-os a partir desta pasta ou por caminho completo. Os atalhos de execução, recursos e instaladores localizam a raiz do repositório automaticamente; o seletor de JDK é um auxiliar chamado pelos instaladores.

- `executar.bat`: inicia a versão Desktop (`:desktop:run`).
- `gerar-instalador-exe.bat`: cria o instalador EXE isoladamente.
- `gerar-pacote-completo.bat`: gera o EXE Windows e o APK Android juntos em `dist/`, substituindo versões antigas.
- `gerar-instalador-msi.bat`: cria o instalador MSI.
- `verificar-jdk-empacotamento.bat`: verifica JDK, `javac` e `jpackage`.
- `selecionar-jdk-empacotamento.bat`: auxiliar usado pelos instaladores.
- `COPIAR-RECURSOS.bat`: sincronização manual de assets Desktop; normalmente o Gradle já faz isso.

O Gradle Wrapper (`gradlew` e `gradlew.bat`) permanece na raiz porque é a entrada oficial de compilação do projeto.


## Empacotamento único

Use `gerar-pacote-completo.bat` ou a configuração **Gerar pacote completo** no Android Studio. As rotinas separadas de EXE/MSI foram descontinuadas para evitar opções duplicadas.

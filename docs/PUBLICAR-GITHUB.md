# Publicar no GitHub

O projeto usa o GitHub CLI (`gh`) para criar o repositório, enviar o código e publicar o instalador na área Releases.

## Primeiro envio do código

1. Abra no Android Studio a pasta raiz que contém `settings.gradle.kts`.
2. Abra **View → Tool Windows → Terminal** e selecione PowerShell.
3. Execute:

   ```powershell
   powershell -ExecutionPolicy Bypass -File .\publicar-github.ps1
   ```

4. Se GitHub CLI não estiver instalado, o script tenta instalá-lo com `winget`.
5. Na primeira execução, o GitHub CLI abre a autenticação oficial no navegador. Entre na conta `JorgeALDev` e autorize o acesso solicitado.
6. Revise a lista de arquivos preparados. O script exige que seja digitado `PUBLICAR` antes de criar o repositório público e enviar a branch `main`.

O repositório de destino é `JorgeALDev/Tormenta-Livros`. O script preserva um `origin` existente, mas interrompe a execução se ele apontar para outro repositório.

### O que entra no Git

- Código Kotlin, Gradle Wrapper e configurações necessárias.
- README, licença, documentação e avisos de terceiros.
- Workflow de compilação/testes.
- Capas, ícone, logotipo e fontes no diretório original `src/desktop/src/desktopMain/composeResources/files/assets/`.
- Configurações compartilhadas de execução do Android Studio.

O diretório `src/desktop/src/desktopMain/resources/assets/` é uma cópia gerada pelo Gradle e fica ignorado para não duplicar os mesmos recursos no histórico.

### O que não entra no Git

- Pastas `build/`, caches do Gradle e arquivos locais da IDE.
- Instaladores `.exe`/`.msi` e arquivos `.zip`.
- PDFs, dados de sessão, preferências locais e arquivos pessoais.
- Credenciais, chaves e configurações locais.

## Publicar o instalador na área Releases

Primeiro gere e teste o EXE no Windows:

```powershell
.\gradlew.bat :desktop:packageExe
```

O arquivo esperado fica em:

```text
desktop\build\compose\binaries\main\exe\Tormenta Livros-1.0.0.exe
```

Depois, no terminal do projeto, execute:

```powershell
powershell -ExecutionPolicy Bypass -File .\publicar-release.ps1
```

O script cria a Release `v1.0.0` no GitHub e anexa o EXE. A Release ficará disponível em:

`https://github.com/JorgeALDev/Tormenta-Livros/releases`

Para versões futuras, gere e teste o novo instalador, atualize `packageVersion` em `src/desktop/build.gradle.kts`, ajuste o nome/tag e as notas da Release antes da publicação.

## Autenticação

O GitHub CLI guarda a autenticação localmente. Não coloque tokens, senhas ou arquivos de credenciais no repositório. Para conferir o login:

```powershell
gh auth status --hostname github.com
gh api user --jq .login
```

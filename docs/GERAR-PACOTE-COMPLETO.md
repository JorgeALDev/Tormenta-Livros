# Gerar o pacote completo (Windows + Android)

Use a configuração **Gerar pacote completo** no Android Studio, execute `scripts/windows/gerar-pacote-completo.bat` ou rode `gradlew.bat :packageAll`.

A tarefa executa primeiro `:desktop:packageExe` e `:androidApp:assembleDebug`. Somente depois de ambas concluírem é que procura o instalador e o APK nas pastas de saída. Essa descoberta em tempo de execução evita procurar o EXE antes da execução de `packageExe`.

A pasta `dist/` recebe dois arquivos com nomes estáveis:

- `Tormenta-Livros-Windows-Setup.exe` — instalador Windows.
- `Tormenta-Livros-Android-debug.apk` — APK Android de desenvolvimento.

Se a geração de uma das plataformas falhar, `dist/` não é atualizada parcialmente. Após a cópia bem-sucedida, versões anteriores `.exe` e `.apk` são removidas somente das pastas de saída correspondentes do Gradle. Outros arquivos em `dist/`, fontes, assets e configurações são preservados.

O APK é a variante `debug`, apropriada para instalação e testes. Para distribuição pública, uma variante `release` assinada deve ser criada separadamente.

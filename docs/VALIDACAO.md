# Estado de validação — versão 1.2.0

## Verificações estáticas desta preparação

- A ponte JavaScript (versão 5) foi verificada com `node --check`; as cópias `shared` e Desktop são idênticas.
- A cópia do script nos recursos Desktop é sincronizada a partir de `shared/src/commonMain/resources/anyflip-reader-bridge.js`.
- A duplicação do catálogo Desktop foi removida; o catálogo de `shared` é a fonte única e o conteúdo era idêntico antes da remoção.
- Os pontos de entrada da ponte foram verificados para limitar comandos a restauração de página; rotinas antigas de ocultação, busca e zoom foram retiradas.
- O catálogo contém dez URLs distintas em `https://online.anyflip.com/`; a presença dos endereços não significa que cada publicação tenha sido testada ao vivo.
- Os workflows YAML foram analisados estaticamente e o workflow Android foi alinhado ao SDK Platform 37.1 declarado no Gradle.
- Os filtros de publicidade e as classes `AdCleaner` foram removidos do código Desktop.
- Os documentos atuais foram revisados para descrever o contrato e a interface novos.

## Limite do ambiente de preparação

O Gradle Wrapper 9.5.0 precisa baixar a distribuição de `services.gradle.org`, mas esta sessão não consegue resolver o host por DNS (`UnknownHostException`). Este ambiente não contém Android SDK nem os componentes nativos JCEF para executar o aplicativo. Portanto, esta preparação não declara builds Gradle nem testes de UI como aprovados.

## Verificações que ainda exigem Windows/Android Studio

- `:shared:jvmTest`
- `:desktop:compileKotlinDesktop`
- `:desktop:desktopTest`
- `:androidApp:testDebugUnitTest`
- `:androidApp:assembleDebug`
- Abrir os dez livros no JCEF e no WebView, conferir a barra nativa, restauração de página e dados locais.
- Testar janelas Windows estreitas/médias, celular, tablet, rotação e multi-window.
- Medir desempenho da publicação no JCEF e comparar com o navegador do sistema; não inferir FPS apenas a partir de alterações da ponte.

## Comandos no PowerShell

```powershell
.\gradlew.bat :shared:jvmTest :desktop:compileKotlinDesktop :desktop:desktopTest :androidApp:testDebugUnitTest :androidApp:assembleDebug
```

A compilação e a execução funcional permanecem pendentes no ambiente Windows do projeto. Não há APK nem instalador Windows incluído neste pacote de código-fonte.

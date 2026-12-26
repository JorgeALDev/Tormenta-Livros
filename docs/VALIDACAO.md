# Estado de validação — versão 1.2.0

## Verificações estáticas da auditoria final

- `commonMain` não importa Android, AWT, Swing ou JCEF.
- Biblioteca, moldura do leitor e Configurações usam implementações Compose compartilhadas.
- Destinos, política de navegação e transições puras das sessões estão em `commonMain`.
- O catálogo de publicações tem uma fonte canônica em `commonMain`; a auditoria remove a cópia Desktop apenas quando o SHA-256 confirma identidade exata.
- O teste `DiceRollerTest` já existe em `commonTest`; uma cópia idêntica em `desktopTest` é removida pelo script da Etapa 6.
- Capas e marcas locais têm origem em `commonMain/resources/assets`; a limpeza de `composeResources` só remove arquivos cuja comparação SHA-256 confirma que são cópias idênticas.
- O `.ico` usado pelo instalador Windows é preservado como recurso específico do Desktop.
- `ReaderAdPolicy`, `AdCleaner`, `AndroidReaderManager`, `BrowserManager` e `anyflip-reader-bridge.js` permanecem fora do escopo da auditoria.

## Validação Gradle conhecida

O último resultado completo informado pelo usuário antes da auditoria da Etapa 6 foi `BUILD SUCCESSFUL` para:

```powershell
.\gradlew.bat :shared:jvmTest :desktop:compileKotlinDesktop :desktop:desktopTest :androidApp:testDebugUnitTest :androidApp:assembleDebug
```

Esse resultado corresponde à Etapa 5. A limpeza da Etapa 6 precisa ser executada e compilada novamente no Windows antes de ser considerada validada.

## Verificações que exigem Windows/Android Studio ou dispositivos reais

- `:shared:jvmTest`
- `:desktop:compileKotlinDesktop`
- `:desktop:desktopTest`
- `:androidApp:testDebugUnitTest`
- `:androidApp:assembleDebug`
- Abrir as publicações AnyFlip do catálogo e conferir a barra nativa, navegação, restauração de página e dados locais.
- Testar leitura dividida em larguras compatíveis, troca/fechamento de abas e restauração após reiniciar.
- Testar celular, tablet, rotação e multi-window Android.
- Iniciar e encerrar JCEF no Windows e validar os atalhos de janela/modo foco.
- Gerar o instalador Windows com `:desktop:packageExe` ou `:packageAll`.

A presença de URLs de leitura no catálogo não significa que todas as publicações tenham sido testadas ao vivo. A compilação não substitui a validação manual dos motores de navegador e das dimensões reais dos dispositivos.

# Aplicativo Android

O aplicativo Android fica no módulo `androidApp`; catálogo, modelos e regras independentes de plataforma ficam em `shared`.

## Estrutura

- `src/commonMain`: catálogo, modelos de livros/sessão, configurações, favoritos e anotações locais.
- `androidApp`: Activity, interface Compose, persistência local e integração com Android WebView.
- `desktop`: Compose Desktop, JCEF e persistência JVM; não depende de APIs Android.

## Requisitos

- Android Studio compatível com API 37.1.
- Android Gradle Plugin 9.3.1 e Gradle Wrapper 9.5.0.
- Kotlin 2.5.0 e Compose BOM 2026.12.00.
- JDK 25 para o daemon Gradle; o código Desktop usa toolchain JDK 21 e a biblioteca compartilhada Android compila para JVM 11.
- Android SDK Platform 37.1 e Build Tools 36.0.0.
- `targetSdk = 36` e `minSdk = 24`.

## Construir e testar

No PowerShell, na raiz do projeto:

```powershell
.\gradlew.bat :shared:jvmTest
.\gradlew.bat :desktop:compileKotlinDesktop
.\gradlew.bat :desktop:desktopTest
.\gradlew.bat :androidApp:testDebugUnitTest
.\gradlew.bat :androidApp:assembleDebug
```

APK de desenvolvimento, quando compilado:

```text
src/androidApp/build/outputs/apk/debug/androidApp-debug.apk
```

## Leitor WebView

- Uma WebView é mantida por sessão aberta; alternar abas não destrói a sessão durante a Activity atual.
- JavaScript e DOM Storage são habilitados porque o leitor AnyFlip depende dessas tecnologias.
- A ponte usa `WebViewCompat.addWebMessageListener` com origem HTTPS limitada a `online.anyflip.com`.
- A ponte lê estado de página e, quando possível, restaura a página salva. Ela não controla zoom, busca, virar página, miniaturas ou sumário.
- Os controles de leitura permanecem na barra nativa do AnyFlip. O menu do Tormenta Livros contém somente funções do aplicativo.
- Navegações principais para fora do caminho da publicação atual são bloqueadas.
- Favoritos, anotações e sessão são armazenados localmente em arquivos privados do aplicativo. Não há login nem sincronização em nuvem.

## Layout adaptável e paridade

- A navegação inferior é usada em janelas compactas; a `NavigationRail` aparece em larguras a partir de 720 dp.
- A Biblioteca é compartilhada pelo `commonMain` e usa grade adaptável com largura mínima variável: 164 dp em telas compactas, 184 dp em larguras intermediárias e 204 dp em telas amplas.
- As abas do leitor podem rolar horizontalmente sem encolher o conteúdo da publicação.
- A leitura dividida só é exibida quando a janela oferece pelo menos 966 dp de largura e 480 dp de altura, permitindo 480 dp para cada publicação e 6 dp para o divisor. Em celulares e janelas menores, uma sessão fica visível por vez; a segunda permanece aberta como aba.
- Na divisão Android, os dois leitores usam proporção igualitária 50/50. O redimensionamento manual do divisor permanece disponível somente na versão desktop.
- A faixa do leitor apresenta Biblioteca e Dividir leitura diretamente; duplicação, segundo livro, anotações, foco, tela cheia, Configurações e Sobre ficam em “Mais opções”.
- Rotação, multi-window e mudanças de largura devem recalcular o layout com base na área disponível, não no tamanho físico declarado do aparelho.
- Recursos e regras do aplicativo acompanham o Desktop, mas as telas se adaptam às convenções Android e ao toque.

## Limites e testes pendentes

- Cada WebView aberta mantém uma sessão Chromium e consome RAM.
- A restauração da página depende de o AnyFlip expor um indicador/campo de página reconhecível.
- Uma Activity recriada pode reconstruir WebViews a partir dos metadados, mas não garante recuperar todo o estado JavaScript interno do leitor.
- Testar em celular estreito, celular em paisagem, tablet, multi-window e, quando disponível, dispositivo dobrável.
- Verificar os dez livros no Android real ou em emulador funcional; esta documentação não afirma validação visual de todas as publicações.

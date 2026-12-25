# Matriz de testes Android

Executar após sincronizar o Gradle no Android Studio e configurar o JDK e Android SDK exigidos em `ANDROID.md`.

## Testes automatizados

```powershell
.\gradlew.bat :shared:jvmTest
.\gradlew.bat :androidApp:testDebugUnitTest
.\gradlew.bat :androidApp:assembleDebug
```

Quando houver emulador conectado:

```powershell
.\gradlew.bat :androidApp:connectedDebugAndroidTest
```

## Celular compacto

- Confirmar que a Biblioteca mostra os dez livros, com cartões sem corte.
- Abrir um livro e confirmar que os controles nativos do AnyFlip permanecem visíveis e utilizáveis.
- Confirmar que a faixa do leitor permanece em uma linha compacta, com Biblioteca, Dividir leitura e Mais opções.
- Abrir Mais opções e confirmar acesso a duplicar sessão, segundo livro, anotações locais, foco, tela cheia, configurações e sobre.
- Alternar para Biblioteca e retornar; verificar que a WebView da sessão continua ativa.
- Criar/remover favorito local e criar/excluir anotação local.
- Fechar e reabrir o aplicativo; verificar restauração dos metadados de sessão e dos dados pessoais.
- Girar o aparelho e conferir que a barra nativa do AnyFlip, abas e menu do aplicativo continuam acessíveis.
- Em largura inferior a 966 dp, confirmar que só uma publicação fica visível por vez.
- Testar botão Voltar, saída do modo foco e saída de tela cheia.

## Tablet, paisagem e multi-window

- Abrir dois livros e selecionar o segundo painel.
- Em largura útil de pelo menos 966 dp e altura de 480 dp, ativar leitura dividida e confirmar dois painéis equilibrados.
- Avançar páginas em um painel e conferir que a outra sessão não muda.
- Reduzir a largura abaixo do limite; uma sessão deve ficar visível, sem fechar a segunda aba.
- Voltar a uma largura maior; a leitura dividida pode reaparecer enquanto a opção continuar ativa.
- Recriar a Activity e confirmar restauração dos metadados. Não exigir que todo o estado JavaScript sobreviva à recriação.

## Segurança e compatibilidade

- Confirmar que a ponte só aceita mensagens HTTPS de `online.anyflip.com`.
- Confirmar que navegações principais externas à publicação atual não são abertas dentro do leitor.
- Confirmar que uma versão de WebView sem a API de mensagem segura mantém a publicação legível, mesmo sem restauração de página.
- Registrar aparelho, versão Android, largura útil e livro quando houver falha.

# Tormenta Livros 1.1.0 — revisão multitarefa

## Leitura multitarefa

- Trocar de aba não fecha nem recria o `CefBrowser` já visitado.
- Sair para a Biblioteca e retornar ao leitor mantém vivas as sessões da execução atual.
- Cada aba é uma sessão independente. O mesmo título pode ser aberto em uma segunda visualização.
- Duas sessões podem ser exibidas lado a lado com divisor redimensionável.
- As sessões não visitadas permanecem como metadados; o JCEF só cria seu navegador na primeira visualização.

## Interface

- Barra de leitura própria mais compacta.
- Modo foco com saída acessível.
- Tela cheia controlada pela janela principal, com `Esc`, `F11` e botão de saída.
- Camada de carregamento própria, sem porcentagem estimada.
- Emblema e divisor ornamentais vetoriais originais, desenhados manualmente.
- Zoom do Chromium e pesquisa textual pelo JCEF.
- Identificação e elementos da plataforma de leitura permanecem preservados.

## Preparação multiplataforma

- Modelos, catálogo, contratos e regras independentes do desktop ficam em `shared/commonMain`.
- O desktop mantém JCEF e Swing em código específico da plataforma.
- A estrutura compartilhada está preparada para receber um destino Android futuro; o aplicativo Android ainda não faz parte desta versão.

## Limites conhecidos

- A divisão simultânea está limitada a dois painéis nesta revisão.
- Cada sessão visitada mantém seu próprio navegador vivo e consome memória. A prioridade é preservar a posição e o estado JavaScript durante a execução, não descarregar páginas automaticamente.
- A posição exata de leitura depois de encerrar e reiniciar o aplicativo depende da persistência oferecida por cada publicação. O URL registrado não garante recuperar a página interna do flipbook.
- A pesquisa não executa OCR e pode não localizar texto renderizado como imagem ou canvas.
- Zoom e pesquisa próprios são comandos do navegador; virar página, miniaturas e sumário continuam no leitor original quando não há integração pública e estável.
- Os templates AnyFlip podem variar entre publicações. A aplicação padroniza sua própria moldura, abas, carregamento, foco e tela cheia.

## Validação

A compilação e os testes desta revisão precisam ser executados no Windows do mantenedor. O ambiente de criação não conseguiu baixar Gradle 9.4.1 por falha de resolução DNS, portanto esta revisão não é declarada como compilada ou validada. Consulte `docs/VALIDACAO.md` e `docs/TESTES-RESPONSIVIDADE-WINDOWS.md`.

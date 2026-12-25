# Testes manuais do leitor AnyFlip

A compilação do projeto não comprova a disponibilidade de cada ferramenta em cada publicação. A conferência deve ser feita nos dez livros, no JCEF e no Android WebView.

## Matriz por publicação

| Publicação | Abre no Desktop | Abre no Android | Barra nativa íntegra | Página atual reconhecida | Restaura página salva | Anotações/favoritos locais |
|---|---|---|---|---|---|---|
| Livro Básico |  |  |  |  |  |  |
| Ameaças de Arton |  |  |  |  |  |  |
| Atlas de Arton |  |  |  |  |  |  |
| Deuses de Arton |  |  |  |  |  |  |
| Heróis de Arton |  |  |  |  |  |  |
| Guia de Deuses Menores |  |  |  |  |  |  |
| A Voz das Marés |  |  |  |  |  |  |
| Guia de NPCs |  |  |  |  |  |  |
| A Libertação de Valkaria |  |  |  |  |  |  |
| Coração de Rubi |  |  |  |  |  |  |

Registrar `OK`, `Não disponível` ou `Falhou`, com versão do app, plataforma, tamanho da janela e detalhes da falha.

## Integridade dos controles nativos

- Confirmar que os controles oferecidos pela publicação continuam visíveis e operáveis.
- Confirmar que a identificação visual e os elementos de publicidade do AnyFlip permanecem intactos.
- Confirmar que o TLivros não mostra uma segunda barra com zoom, navegação, pesquisa ou miniaturas.
- Confirmar que os recursos locais do aplicativo não alteram os favoritos/anotações nativos do AnyFlip.

## Restauração da página

- Avançar algumas páginas e alternar para outra aba; retornar e conferir a posição.
- Fechar e reabrir o aplicativo e verificar se a página salva é restaurada quando a publicação expõe o campo necessário.
- Registrar livros em que o contador não é reconhecido ou em que o campo nativo não aceita a página solicitada.

## Responsividade e sessões

- Desktop: testar larguras aproximadas de 640, 800, 1024, 1180 e 1440 dp.
- Android: testar celular compacto, celular em paisagem, tablet e multi-window.
- Confirmar que a leitura dividida só exibe dois painéis acima do limite de largura de cada plataforma.
- Reduzir a largura enquanto a divisão está ativa; confirmar que nenhuma sessão é encerrada.
- Alternar abas e duplicar a mesma publicação; confirmar que cada sessão mantém estado independente durante a execução.

## Desempenho

Comparar a mesma publicação no JCEF e no Chrome/Edge, com uma sessão e depois duas sessões abertas. Registrar fluidez percebida, uso de RAM e tempo de abertura. Não considerar a redução de inspeções da ponte como prova de que o FPS ou as animações do AnyFlip melhoraram; isso precisa ser medido no ambiente real.

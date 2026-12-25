# Tormenta Livros 1.1.1 — refinamento da interface de leitura

## Alterações

- Barra do Tormenta Livros reorganizada em uma faixa compacta, com botões visuais consistentes e abas menores.
- Comandos próprios para página anterior/próxima, miniaturas e sumário tentam acionar controles identificáveis no DOM da publicação; os resultados dependem do template de cada livro.
- Mantidos o zoom do Chromium e a pesquisa textual do JCEF como alternativas de navegação próprias do aplicativo.
- Emblema original redesenhado manualmente em SVG/PNG, com brasão circular, livro aberto e acabamento vinho/dourado. O arquivo antigo da marca não veio no ZIP de análise e não foi reconstruído a partir de uma captura.
- Ícone da janela atualizado para o emblema original do aplicativo.
- Versão do instalador atualizada para 1.1.1.

## Limites de integração

Os livros continuam sendo publicados e renderizados pelo AnyFlip. Esta revisão não remove anúncios nem elementos de identificação da plataforma. Os termos oficiais do serviço proíbem alterar ou ocultar publicidade e elementos de marca. A permissão geral para incorporar um leitor não demonstra autorização específica para essas alterações.

Os controles de miniaturas, sumário e navegação são identificados por atributos comuns do DOM e atalhos do leitor. Como os templates variam, a disponibilidade precisa ser verificada individualmente em cada publicação. Se um botão não responder num livro específico, os controles nativos desse leitor continuam disponíveis.

## Validação

A revisão deve ser compilada e testada no Windows com:

```powershell
.\gradlew.bat :shared:jvmTest
.\gradlew.bat :desktop:compileKotlinDesktop
.\gradlew.bat :desktop:desktopTest
.\gradlew.bat :desktop:run
```

A criação deste pacote não substitui a validação no computador Windows do mantenedor.

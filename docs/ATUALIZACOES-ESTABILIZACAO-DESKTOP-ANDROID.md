# Atualizações de arquitetura — Desktop e Android

## Responsabilidade do leitor

Os controles internos da publicação permanecem na interface nativa do AnyFlip. A barra do Tormenta Livros não replica navegação por página, zoom, busca, sumário, miniaturas ou favoritos nativos. O menu do aplicativo concentra apenas funções de sessão e recursos locais do TLivros.

## Ponte de estado

- A ponte JavaScript publica o estado de página quando o contador/campo está acessível.
- A única ação que a ponte executa é restaurar a página salva.
- A inspeção completa do DOM é espaçada; atualizações intermediárias reutilizam elementos reconhecidos.
- Não há `MutationObserver` abrangente sobre o DOM do flipbook.
- Os timers da ponte são suspensos em sessões ocultas e reativados quando a sessão volta à tela.
- Estilos de controles nativos marcados por versões anteriores do TLivros são restaurados.
- O código não bloqueia requisições de publicidade nem remove controles, logotipos ou identificação do AnyFlip.

## Interfaces

- Desktop: abas roláveis e menu do aplicativo; leitura dividida disponível a partir de 1180 dp.
- Android: navegação inferior em janelas compactas, `NavigationRail` a partir de 720 dp, grade adaptável e divisão a partir de 840 dp de área útil do leitor.
- As regras e modelos de sessão, catálogo e dados pessoais são compartilhados em `shared`. JCEF e WebView continuam como adaptadores próprios.

## Validação

A validação estática do código não substitui compilação e testes reais. As dez publicações precisam ser abertas no JCEF e no WebView para verificar controles nativos, restauração de página e estado de sessão. A responsividade exige testes em janelas Windows pequenas e médias, celulares, tablets, orientação e multi-window.

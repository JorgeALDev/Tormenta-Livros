# Leitores AnyFlip — auditoria de endereços

## Diferenças entre os endereços

Os endereços antigos dos dez livros terminavam em `/mobile/index.html`. Esse caminho aponta para a saída móvel do flipbook, que o AnyFlip publica na pasta `mobile`. A documentação do AnyFlip explica que a versão móvel pode ser gerada junto com a saída HTML/ZIP e que os arquivos da pasta `mobile` são publicados separadamente.

Para o aplicativo Windows, o catálogo agora utiliza a rota principal do leitor: `https://online.anyflip.com/{conta}/{publicacao}/`. O host e os dois identificadores continuam iguais; foi removido somente o caminho `/mobile/index.html`. A rota principal é a que o AnyFlip disponibiliza ao abrir a publicação pelo seu link de leitura. Ela exige JavaScript habilitado no navegador incorporado.

Os códigos variam porque identificam contas/publicações diferentes, não por causa do sistema operacional. As dez rotas integradas usam a mesma estrutura de URL.

## Rotas cadastradas

| Livro no aplicativo | Identificador da publicação | Rota integrada |
|---|---|---|
| Tormenta20 — Livro Básico (Jogo do Ano) | `jbukt/ljji` | `https://online.anyflip.com/jbukt/ljji/` |
| Ameaças de Arton | `arbyd/nccd` | `https://online.anyflip.com/arbyd/nccd/` |
| Atlas de Arton | `ntfeh/tpky` | `https://online.anyflip.com/ntfeh/tpky/` |
| Deuses de Arton | `gjwhv/cfnx` | `https://online.anyflip.com/gjwhv/cfnx/` |
| Heróis de Arton | `gjwhv/zugl` | `https://online.anyflip.com/gjwhv/zugl/` |
| Guia de Deuses Menores | `gjwhv/lxau` | `https://online.anyflip.com/gjwhv/lxau/` |
| A Voz das Marés | `ltqmw/soyl` | `https://online.anyflip.com/ltqmw/soyl/` |
| Guia de NPCs | `jdxne/tdhs` | `https://online.anyflip.com/jdxne/tdhs/` |
| A Libertação de Valkaria | `yfsba/eiav` | `https://online.anyflip.com/yfsba/eiav/` |
| Coração de Rubi | `fnvlm/zvox` | `https://online.anyflip.com/fnvlm/zvox/` |

## Observações da verificação

- As dez URLs anteriores tinham o mesmo sufixo `/mobile/index.html`; portanto, eram todas rotas de leitor móvel, não uma mistura de PC e mobile.
- Os prefixos `online.anyflip.com/{conta}/{publicacao}` variam por livro. Isso é esperado e identifica a publicação específica.
- A página do AnyFlip acessada pela rota pública `/basic/` é a versão de texto/índice e não deve ser confundida com o leitor flipbook.
- A publicação cadastrada como **A Voz das Marés** aparece no AnyFlip com o título externo **Sobrevivendo ao Horror v1.2**; o texto indexado contém a aventura A Voz das Marés. A descrição do registro deixa essa relação explícita para evitar confusão.
- A consulta externa consegue confirmar títulos e rotas indexadas, mas o leitor principal depende de JavaScript. A confirmação visual final de todas as dez páginas deve ocorrer no JCEF em execução no Windows.
- Sessões já salvas na versão anterior podem conter endereços terminados em `/mobile/index.html`. O aplicativo agora descarta apenas esse endereço antigo ao restaurar uma aba e inicia o mesmo livro pela rota principal de desktop.

## Referências técnicas

- [AnyFlip — Publish to Local: Standard Output](https://anyflip.com/manual/publish-to-local-standard-output.html): descreve a saída HTML e a saída móvel separada, incluindo a pasta `mobile`.
- [AnyFlip — Upload Online](https://anyflip.com/manual/upload-online.html): descreve o acesso às publicações pelo navegador em PC, Mac e dispositivos móveis.
- [AnyFlip FAQ](https://anyflip.com/faq/): requisitos de navegador, HTML5 e JavaScript.

O aplicativo armazena apenas os endereços e metadados do catálogo. A disponibilidade e a autorização de cada publicação continuam sob responsabilidade dos respectivos titulares e da plataforma que a hospeda.


## Padronização visual e controle do aplicativo

O AnyFlip documenta modelos e configurações que podem variar por publicação. Toolbar, cores, exibição dos botões e o botão de tela cheia são configuráveis no processo de publicação. Como os links do catálogo pertencem a publicações externas e contas não administradas pelo aplicativo, o Tormenta Livros não consegue impor o mesmo template ou a mesma toolbar dentro de todos os leitores.

O aplicativo padroniza a área que envolve o navegador e mantém próprios os controles de abas, sessões, modo foco, tela cheia da aplicação e leitura dividida. Navegação, zoom, pesquisa, miniaturas, sumário e os demais comandos de leitura permanecem sob responsabilidade da interface nativa do AnyFlip. O Tormenta Livros não injeta uma barra substituta nem filtra controles, identificação visual ou publicidade da publicação.

A documentação do AnyFlip indica `?pageIndex=4` como exemplo de endereço para abrir diretamente uma página. Também documenta a opção **Restore Session**, configurada pelo publicador, para lembrar a página anterior. Isso não garante que todas as publicações atuais usem a opção nem que o índice atual apareça na URL enquanto o usuário navega. O Tormenta Livros, portanto, mantém vivo o `CefBrowser` de cada sessão enquanto o aplicativo está aberto, evitando destruí-lo quando o usuário troca de aba ou retorna à Biblioteca.

## Referências adicionais

- [AnyFlip — Flip Book Features](https://client.anyflip.com/manual/flip-book-features.html)
- [AnyFlip — Toolbar Settings](https://client.anyflip.com/manual/template-settings-design-settings-tool-bar-settings.html)
- [AnyFlip — Restore Session](https://client.anyflip.com/manual/template-settings-design-settings-flash-display-settings.html)
- [AnyFlip — Customize Flipbook Settings](https://client.anyflip.com/manual/online-conversion-customize-publication.html)

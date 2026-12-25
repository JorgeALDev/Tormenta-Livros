# Integração com o leitor AnyFlip

## Princípio

O AnyFlip é responsável pelos controles de leitura da própria publicação. O Tormenta Livros não replica esses botões nem tenta impor um layout interno único em publicações de terceiros.

Permanecem na interface nativa do AnyFlip os recursos oferecidos por cada publicação, como navegação entre páginas, ir para página, zoom, ajuste, miniaturas, busca, sumário, favoritos e tela cheia do leitor. A disponibilidade e a aparência podem variar entre livros.

O menu do Tormenta Livros contém somente funções do aplicativo: biblioteca, abas e sessões, duplicar sessão, escolher segundo painel, leitura dividida, favoritos locais, anotações locais, modo foco, tela cheia da aplicação, configurações e informações.

## Arquitetura

```text
src/commonMain
  ReaderRuntimeSnapshot
  ReaderBookmark / ReaderAnnotation
  catálogo e regras de sessão
          |
          +--------------------------+
          |                          |
          v                          v
Desktop / JCEF                Android / WebView
AnyFlipReaderBridge           AndroidReaderManager
          |                          |
          +------------+-------------+
                       |
                       v
          anyflip-reader-bridge.js
          - leitura de estado da página
          - detecção do campo de página
          - restauração da página salva
                       |
                       v
          Menu do aplicativo TLivros
          - sessões e abas
          - favoritos/anotações locais
          - divisão, foco e configurações
```

JCEF e WebView são adaptadores específicos. Os modelos de livro, estado de sessão, favoritos e anotações ficam em `shared`.

## Escopo da ponte JavaScript

A ponte só precisa conhecer o estado de página para restaurar uma sessão:

1. identifica um rótulo ou campo de página quando reconhecível;
2. publica página atual, total e rótulo para o aplicativo;
3. detecta o campo editável que o AnyFlip expõe para ir a uma página;
4. envia a página salva ao campo nativo e atualiza o snapshot depois da tentativa;
5. suspende seus timers quando a sessão fica oculta e os reativa ao voltar.

A inspeção completa do estado ocorre em intervalo limitado; atualizações intermediárias reutilizam elementos já encontrados. A ponte não instala um `MutationObserver` abrangente sobre o DOM do flipbook. Isso reduz o trabalho próprio do aplicativo, mas não interrompe as animações nem o JavaScript do AnyFlip.

A ponte também restaura estilos marcados por versões anteriores do TLivros que tenham ocultado controles nativos. Não esconde logotipos, identificação, controles ou publicidade do AnyFlip.

## Compatibilidade e limites

- Os templates e os campos internos variam entre publicações e podem mudar sem aviso.
- Nem todo leitor expõe um contador ou campo de página acessível. Nesse caso, a leitura continua disponível, mas a restauração automática pode não funcionar.
- A inspeção de frames no JavaScript principal está limitada às regras de mesma origem. No Desktop, o JCEF enumera os frames do navegador e pode instalar a ponte nos frames AnyFlip que reconhece; no Android, o listener seguro é restrito à origem HTTPS permitida.
- Pesquisa, zoom, navegação, miniaturas e demais ferramentas ficam sob responsabilidade da interface nativa do AnyFlip. O TLivros não cria fallback de busca textual com Chromium/WebView.
- Favoritos e anotações locais do TLivros não substituem as ferramentas nativas da publicação.
- Nenhuma das dez publicações deve ser considerada manualmente validada apenas porque o projeto compila; a conferência visual e funcional requer abrir cada livro no JCEF e no WebView.

## Publicações cadastradas

| Livro | Identificador da publicação |
|---|---|
| Tormenta20 — Livro Básico (Jogo do Ano) | `jbukt/ljji` |
| Ameaças de Arton | `arbyd/nccd` |
| Atlas de Arton | `ntfeh/tpky` |
| Deuses de Arton | `gjwhv/cfnx` |
| Heróis de Arton | `gjwhv/zugl` |
| Guia de Deuses Menores | `gjwhv/lxau` |
| A Voz das Marés | `ltqmw/soyl` |
| Guia de NPCs | `jdxne/tdhs` |
| A Libertação de Valkaria | `yfsba/eiav` |
| Coração de Rubi | `fnvlm/zvox` |

Os identificadores são metadados do catálogo, não uma afirmação de que todos os leitores têm a mesma versão ou o mesmo template.

# Tormenta Livros 1.1.2 — versão reconciliada

Esta revisão segue as escolhas feitas após comparar as versões original e multitarefa.

## Restaurado da versão original

- Identidade visual e logotipo utilizados antes da reformulação.
- Barra superior com voltar, avançar, recarregar, pesquisa e maximizar/restaurar.
- `AdCleaner`, filtros de recursos, limpeza visual e bloqueio de pop-ups da implementação anterior.
- Placeholder simples do leitor; a tela de carregamento decorativa foi removida.
- Ornamentos e símbolos acrescentados na revisão visual foram removidos.

## Mantido da versão multitarefa

- Sessões independentes, inclusive duas sessões do mesmo livro.
- Duas visualizações lado a lado, com divisor redimensionável.
- Criação do navegador somente na primeira exibição da sessão.
- Navegadores já abertos permanecem vivos ao alternar abas ou ir à Biblioteca.
- Tela cheia controlada pela janela principal e atalhos `Esc`/`F11`.
- Modo foco, sem fechar as abas existentes.
- Módulo `shared` em Kotlin Multiplatform, preparado para receber o destino Android futuramente.

## Limites conhecidos

- Duas sessões simultâneas na tela; várias abas podem continuar abertas.
- Cada sessão visitada mantém uma instância JCEF ativa e consome RAM.
- A posição interna do flipbook após encerrar completamente o aplicativo depende da publicação.
- A limpeza usa uma lista de domínios e seletores heurísticos. A estrutura HTML pode variar entre publicações e deve ser verificada nos livros cadastrados.
- Esta revisão precisa ser compilada e testada no Windows do mantenedor antes de ser considerada validada.

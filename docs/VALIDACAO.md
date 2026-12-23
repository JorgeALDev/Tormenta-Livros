# Estado de validação desta entrega

## Verificado neste ambiente
- A estrutura de pastas e arquivos foi criada e o ZIP final passou no teste de integridade.
- O bootstrap Java incluído compila com `javac --release 17`.
- O parser de rolagem compila com Kotlin 1.9 e passou em testes determinísticos de expressões positivas, negativas, `d20` e entradas malformadas.
- A política de URL foi testada com um endereço interno e outro externo.
- A classificação dos domínios de publicidade foi testada com domínios bloqueados e endereço normal do AnyFlip.
- O `gradle-wrapper.properties` fixa a distribuição oficial Gradle 9.4.1 e o SHA-256 correspondente.
- O catálogo preserva os sete endereços que já estavam no repositório Android original; entradas adicionais permanecem sem URL até serem configuradas.

## Não verificado
- Sincronização Gradle: o ambiente de preparação não conseguiu baixar plugins e dependências Maven/Gradle.
- Compilação completa Kotlin/Compose/JCEF.
- Execução do JCEF e renderização do leitor no Windows.
- Geração de EXE/MSI.
- Funcionamento dos filtros em todas as publicações, pois o HTML pode variar entre livros.
- Pesquisa textual em páginas renderizadas como imagem/canvas.
- Restauração do número exato da página do flipbook depois de reiniciar: depende também de como o próprio leitor AnyFlip salva a posição no perfil do Chromium.

Esta entrega é um projeto-fonte preparado para sincronização e teste no Windows. Não é um instalador já compilado nem uma build integralmente validada.

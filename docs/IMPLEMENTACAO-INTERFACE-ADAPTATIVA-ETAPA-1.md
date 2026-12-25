# Implementação adaptativa — etapa 1

Esta etapa reduz a altura ocupada pelos comandos do leitor e torna a leitura dividida mais conservadora, sem remover ações ou encerrar sessões escondidas.

## Alterações

- `ReaderLayoutPolicy` agora exige 480 dp por publicação, mais um divisor de 6 dp: largura mínima de 966 dp e altura mínima de 480 dp.
- A faixa de comandos Android e desktop foi substituída por uma linha compacta com Biblioteca, Dividir leitura e Mais opções. Os demais comandos continuam disponíveis no menu suspenso.
- A barra lateral desktop pode ser recolhida e expandida manualmente em janelas que comportam a navegação completa. Em janelas estreitas, continua compacta automaticamente.
- O divisor Swing do desktop respeita uma proporção máxima de 65/35 e uma largura mínima dinâmica de 480 dp por painel, considerando a escala da tela.
- Quando o espaço cai abaixo do mínimo, somente o leitor principal é exibido. A outra sessão continua aberta e pode reaparecer quando a janela crescer.
- Os testes unitários da política compartilhada foram ampliados para os novos limites.

## Não alterado nesta etapa

- URLs e estrutura das dez publicações AnyFlip.
- Ponte JavaScript entre o aplicativo e o AnyFlip.
- Políticas de publicidade e identificação do provedor.
- Gerenciamento e recuperação das instâncias JCEF/WebView.
- Catálogo, capas, anotações, favoritos e serialização das sessões.

## Validação

Os limites da política compartilhada foram exercitados com um pequeno teste Kotlin independente, e o cálculo do intervalo do divisor foi testado com `JSplitPane` em modo headless. Os dois testes isolados passaram. Uma varredura de sintaxe não encontrou erros nas duas telas Compose alteradas.

A tentativa de executar Gradle não pôde baixar a distribuição `gradle-9.5.0` porque o ambiente de trabalho estava sem acesso DNS a `services.gradle.org`. Portanto, ainda não foi possível executar a compilação completa, os testes Gradle nem validar a interface em um aparelho/emulador ou em uma janela Windows real. Esses testes precisam ser executados no Android Studio e no Windows antes de considerar a etapa finalizada.

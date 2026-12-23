# Relatório — Módulo 45 (Painéis e monitoramento)

Último módulo da Etapa 09.

## Entregue
Painel de monitoramento com tela, contadores em todas as máquinas, receita, modelo, texturas, loot e traduções.

| Item do plano | Onde |
|---|---|
| Estado das máquinas | topo da tela e luz do bloco |
| Energia consumida, produção, eficiência, cargas | embaixo, à esquerda |
| Temperatura, pressão | leituras (pressão ainda sem bloco que a forneça) |
| Alarmes | embaixo, à direita |
| Histórico | gráfico de 2 minutos e registro de problemas |

## Verificado (executado)
- 565 testes com shim mínimo de JUnit e substituto da JOML: 565/565 (6 novos): histórico, ritmo, registro de problemas, escala do gráfico, contadores de energia e lotes, eficiência do motor.
- A tela foi desenhada fora do jogo pelo próprio código dela, com uma fonte parecida: os textos cabem. Isso corrigiu o cabeçalho e a lista de problemas, que cortavam palavras.
- Todo item tem como ser obtido, todo texto tem tradução, todo modelo tem textura.
- Tipos do lado Minecraft contra stubs escritos à mão. Isso NÃO prova que a API real é igual.

## NÃO verificado
- Build e execução com o NeoForge real. Registros e codecs não foram compilados nem com stubs.
- Em jogo: abrir a tela, pacotes entre servidor e cliente, fonte real do Minecraft.

## Limitações
- Um painel mostra um bloco; não há visão geral da fábrica.
- O gráfico recomeça ao recarregar o mundo. Contadores e problemas ficam salvos.
- A placa em si não mostra números, só a luz.

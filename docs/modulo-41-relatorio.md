# Relatório — Módulo 41 (Sensores)

Primeiro módulo da Etapa 09.

## Entregue
Bloco Sensor (receita, modelo, texturas, loot, traduções), capability `measurable` e leituras em todas as máquinas, eixos e na mesa de moldagem.

## Verificado (executado)
- 526 testes com shim mínimo de JUnit e substituto da JOML: 526/526 (8 novos): faixa de sinal, histerese, ausência de leitura, estados, calibração e gravação, leituras de eixo, fluido e eletricidade iguais às da simulação, texto.
- Todo item tem como ser obtido, todo texto tem tradução, todo modelo tem textura.
- Tipos do lado Minecraft contra stubs escritos à mão. Isso NÃO prova que a API real é igual.

## NÃO verificado
- Build e execução com o NeoForge real. Registros e codecs não foram compilados nem com stubs.
- O bloco em jogo: posição do modelo em cada face, sinal chegando ao redstone, leitura de baús.

## Limitações
- Pressão, tensão, corrente e vazão estão prontas na lógica, mas nenhum bloco as oferece ainda.
- A referência é calibrada pela leitura atual; digitar um número fica para os painéis (Módulo 45).
- O sinal sai fraco (não atravessa blocos sólidos).
- O sensor não cai se o bloco medido for quebrado: passa a dar sinal 0.

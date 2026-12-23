# Relatório — Módulo 43 (Lógica industrial)

## Entregue
Bloco Módulo lógico com 12 funções, receita, modelo, texturas, loot e traduções.

| Item do plano | Função |
|---|---|
| Condições | E, OU, Só uma |
| Comparações | A partir de, Abaixo de |
| Limites | Limite |
| Sequências | Sequência |
| Temporizações | Atraso para ligar, Atraso para desligar, Pulso |
| Estados | Memória |
| Intertravamentos | Intertravamento |

## Verificado (executado)
- 547 testes com shim mínimo de JUnit e substituto da JOML: 547/547 (10 novos): cada função; duração exata dos tempos; salvar e carregar a cada tick não muda o resultado; dados inválidos recusados; e um circuito com sensor, memória e embreagem na rede de eixos, em que o motor pega a carga uma única vez.
- Todo item tem como ser obtido, todo texto tem tradução, todo modelo tem textura.
- Tipos do lado Minecraft contra stubs escritos à mão. Isso NÃO prova que a API real é igual.

## NÃO verificado
- Build e execução com o NeoForge real. Registros e codecs não foram compilados nem com stubs.
- O bloco em jogo: ligação com o fio de redstone, laços entre módulos, aparência.

## Limitações
- Trocar a função ou o ajuste recomeça a contagem.
- Sinais só de 0 a 15; comparar em RPM ou °C é feito no sensor.
- Regras com várias entradas e saídas num bloco só ficam para o Módulo 44.

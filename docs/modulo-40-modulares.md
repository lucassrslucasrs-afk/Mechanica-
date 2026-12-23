# Máquinas modulares e escalabilidade (Módulo 40)

Uma máquina grande é um **núcleo** com **módulos** encostados, em qualquer formato. Não há tamanho nem planta fixa: a máquina rende conforme os módulos que tem, até 128.

## Núcleos
| Núcleo | Precisa de | Aceita também |
|---|---|---|
| **Motor** | 2 estruturas, 1 queimador, 1 turbina, 1 mancal | resfriamento |
| **Processamento** | 2 estruturas, 1 acionamento, 1 mancal e uma máquina pequena dentro | resfriamento |

O eixo fica atrás do núcleo.

## Módulos
| Módulo | Efeito |
|---|---|
| Estrutura | sustenta 3 outros módulos |
| Queimador | 100 kW de combustível |
| Turbina | até 40 kW no eixo; mais turbinas por queimador melhoram o rendimento |
| Mancal | 3000 N·m de torque |
| Resfriamento | evita superaquecer |
| Acionamento | multiplica o ritmo do processamento |

A peça mais fraca limita a máquina: queimadores demais para poucas turbinas não adiantam.

## Montagem
O núcleo confere a cada segundo e diz o que falta ao clicar nele:
- **estrutura**: módulo sem encostar em estrutura ou no núcleo; módulos demais por estrutura; mais de 128 módulos;
- **compatibilidade**: módulo que não serve; dois núcleos ligados;
- **mínimos**: o que falta e quanto.

## Exemplos de motor
O motor pequeno dá 15 kW.

| Estrutura | Queimador | Turbina | Mancal | Resfriamento | Potência | Um carvão dura |
|---|---|---|---|---|---|---|
| 2 | 1 | 1 | 1 | 0 | 31 kW | 40 s |
| 3 | 2 | 3 | 2 | 1 | 72 kW | 20 s |
| 6 | 4 | 6 | 4 | 2 | 143 kW | 10 s |
| 12 | 8 | 14 | 7 | 5 | 297 kW | 5 s |
| 32 | 24 | 36 | 20 | 16 | 859 kW | 2 s |

Gasta conforme a carga. Motores grandes precisam de funil e estoque.

## Processamento grande
Clicar no núcleo com um britador, moedor ou outra máquina do Módulo 37: ela define o processo. Cada acionamento soma uma vez a potência da máquina pequena. Em escala se perde menos: até 20 % menos energia por lote. Os limites de material **não** mudam: britador grande continua recusando ferro.

8 acionamentos com britador pedem 64 kW: um motor modular médio.

## Estender
Novo tipo de máquina: um valor em `ModularBlueprint`, a conta em `ModularPerformance` e um núcleo que use `ModularCore`.

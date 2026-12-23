# Módulo 41 — Sensores

Um único bloco, o **Sensor**, preso à face do bloco que ele mede. Lê o valor real da simulação e o transforma em sinal de redstone (0 a 15).

## Uso
| Ação | Resultado |
|---|---|
| Agachar e clicar numa máquina com o sensor na mão | prende o sensor nela |
| Mão vazia | mostra leitura, modo e sinal |
| Agachado, mão vazia | troca a grandeza e volta ao ajuste de fábrica |
| Tocha de redstone | troca o modo: proporcional, liga acima, liga abaixo |
| Pó de redstone | usa a leitura atual como referência |

Nada é gasto. No modo proporcional a referência dá sinal 15; nos outros, ela é o limite, com 2% de folga para o sinal não piscar (sem folga em itens e estado). Temperatura conta a partir de 0 °C. Sem nada para medir, o sinal é 0 em qualquer modo.

## O que dá para medir
| Grandeza | Onde |
|---|---|
| Rotação, torque, potência | eixos e máquinas ligadas a eles |
| Temperatura | motores com calor próprio, fundição, forno de tratamento, mesa de moldagem |
| Itens | qualquer bloco com inventário, inclusive baú e outros mods |
| Nível | qualquer bloco com tanque de fluido, inclusive de outros mods |
| Estado da máquina | todas as máquinas; no modo proporcional, o sinal é o número do estado |
| Pressão, tensão, corrente, vazão | **só na lógica**: ainda não há bloco de vapor, elétrico ou de cano |

## Arquitetura
- `api.sensor.IMeasurable`, capability `mechanica:measurable`: um bloco informa todas as suas leituras. Outros mods podem implementá-la.
- `automation.sensor` (Java puro): `Readings` só traduz os estados da simulação, sem recalcular física; `SensorSettings` faz sinal, histerese e calibração; `QuantityFormat` escolhe as unidades do texto.
- `automation.minecraft`: `BlockReadings` junta as leituras do bloco com itens e fluidos; `SensorBlock(Entity)` lê a cada 4 ticks e nunca carrega chunks.
- `OperableBlock` foi separado de `MachineBlock`, para que os blocos de automação usem os mesmos cliques.

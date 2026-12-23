# Módulo 54 — Equilíbrio econômico

**Regra:** a automação economiza trabalho e produz mais, mas custa infraestrutura. A máquina grande só compensa quando a fábrica cresce.

## Como foi medido
`Economy` (nos testes) lê **todas as receitas do mod** e calcula energia, tempo e desgaste com as mesmas fórmulas que rodam no jogo. O preço de cada item é o do jeito mais barato de fazê-lo, contado em **lingotes de ferro**. O preço da máquina entra à parte, no tempo para se pagar.

O valor dos itens do jogo é uma escolha: 1 carvão = 0,5; ferro bruto = 0,875; cobre bruto = 0,375; diamante = 12; tora = 0,2. Mudar esses valores muda os resultados.

Energia: 1 carvão = 4 MJ, e o motor pequeno aproveita 30 %. Derreter gasta cerca de 0,4 carvão por lingote com o cadinho cheio; temperar, 0,9.

## O que estava errado e mudou
| Problema | Antes | Agora |
|---|---|---|
| Briquete não compensava: tinha a mesma energia da serragem usada | 16 serragens | 8 serragens |
| Módulos grandes caros demais: o motor grande custava mais por kW que vários pequenos | 1 por montagem | 2 por montagem (rolamentos, queimador, turbina, resfriamento, acionamento) |
| Serra lenta demais para tábuas | 18 s por tora | 9 s por tora |
| Moer cobre dava prejuízo: usava a dureza da pedra | 31 s | 22 s, com a dureza do minério de cobre |

## Investimento
| Item | Custo (lingotes) |
|---|---|
| Prensa / motor pequeno | 7 / 14 |
| Moedor | 6 |
| Serra | 11 |
| Torno / furadeira / fresadora | 13 / 14 / 14 |
| Montadora | 13 |
| Fundição | 16 |
| Britador | 19 |
| Núcleo de processamento | 21 |
| Núcleo de motor | 41 |

Prensa e motor, a primeira oficina, custam 21 lingotes.

## O que a automação devolve
| Uso | Ganho | Paga-se em |
|---|---|---|
| Moer ferro | 25 % a mais de lingotes | 66 min de trabalho, com o motor incluído |
| Moer cobre | 25 % a mais | 2 h 30 min |
| Serrar | 6 tábuas + 1 serragem por tora (na mão: 4) | depende de quanta madeira você usa |

Na mão é mais rápido para pouca coisa: o moedor leva 31 s por minério, a fornalha 10 s. O ganho é não precisar estar ali.

| Em série | Bancada | Montadora |
|---|---|---|
| Esteira | 1,18 | 0,68 |
| Sensor | 1,84 | 1,12 |
| Módulo lógico | 1,47 | 1,11 |

## Quando a máquina grande compensa
Contando um carregador para abastecer cada máquina.

| Motor | Custo por kW |
|---|---|
| Pequeno | 1,90 |
| Grande, 1 queimador | 2,61 |
| Grande, 2 queimadores | 1,83 |
| Grande, 3 queimadores | 1,57 |
| Grande, 5 queimadores | 1,36 |

| Processamento | Custo por "moedor equivalente" |
|---|---|
| Moedor pequeno | 20,5 |
| Grande, 1 acionamento | 58,9 |
| Grande, 4 | 24,0 |
| Grande, 8 | 19,2 |
| Grande, 20 | 15,4 |

Além disso, o motor grande rende até 40 % (o pequeno, 30 %) e o processador grande economiza até 20 % de energia.

## Ferramentas de corte
| Ferramenta | Custo | Durabilidade | Custo por 1000 usos |
|---|---|---|---|
| Aço | 3,2 | 400 | 8,1 |
| Aço temperado | 4,3 | 1500 | 2,9 |
| Diamante | 14,2 | 5000 | 2,8 |

A de diamante não é mais barata: ela existe para materiais duros e para parar menos.

## Para ajustar
Quase todos os números ficam em `data/mechanica/mechanica/` e `data/mechanica/recipe/`. Quem mudar algo pode rodar os testes: `EconomyTest` acusa receita que cria valor do nada, máquina que nunca se paga e etapa mais barata que a anterior.

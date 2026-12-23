# Sistema geral de máquinas (Módulo 36)

## O que uma máquina declara (`industrial.machine.MachineSpec`)
| Item do plano | Campo |
|---|---|
| Entradas e saídas | `ports` (item, fluido, eixo, eletricidade, calor) |
| Energia e potência | `ratedWatts`, `minPowerFraction` |
| Capacidade | `batchKg` por lote e `strengthPascals` (dureza máxima do material) |
| Condições operacionais | `conditions`: faixa de RPM, temperatura, pressão... |
| Componentes necessários | `components` |
| Controle | `controls`: chave e ritmo |
| Aquecimento e desgaste | `thermal`, `wear` |

Só a potência é obrigatória. O que não é declarado não se aplica.

## Estados e motivos
Toda parada tem um estado padronizado e um motivo (`MachineIssue`):

| Estado | Motivos |
|---|---|
| Desligada | chave desligada |
| Aguardando | sem entrada, sem energia, condição abaixo do mínimo |
| Operando | |
| Sobrecarga | material duro demais ou em excesso, condição acima do máximo |
| Superaquecida | passou da temperatura máxima; volta a 90 % dela |
| Bloqueada | saída cheia, falta componente, eixo travado |
| Danificada | desgaste total |

## Como funciona (`Machine`)
- **Por lotes** (`tick` + `MachineWork`): cada lote custa uma energia. O progresso anda conforme a energia recebida e espera se faltar.
- **Contínua** (`check` + `operated`): motores, bombas.
- Desgaste gasta mais energia para o mesmo trabalho.

## Primeiros blocos
| Bloco | Receita | Uso |
|---|---|---|
| **Motor a combustível** | 4 ferros, pistão, alto-forno, 2 cobres, eixo | queima carvão, madeira etc. O eixo sai por trás |
| **Eixo** (4 por receita) | ferro, cobre, ferro na vertical | transmite rotação em linha reta |

- Clicar no motor com combustível abastece; com lingote de ferro, conserta 25 %; com a mão vazia, mostra RPM, potência, combustível, temperatura e desgaste; agachado com a mão vazia, liga e desliga. Funis abastecem.
- Clicar no eixo mostra a rotação.
- O motor queima até 50 kW (o ritmo de uma fornalha) e entrega até 15 kW. Sem carga, gasta 5 %: um carvão dura ~27 min.

## Rede no mundo
`mechanical.grid.ShaftGrid` liga sozinho os blocos com pontas de eixo frente a frente. `LevelShafts` guarda uma rede por mundo; ela não é salva, os blocos se inscrevem ao carregar.

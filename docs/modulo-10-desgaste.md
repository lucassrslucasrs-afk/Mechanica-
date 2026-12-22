# Desgaste e manutenção (Módulo 10)

## Estados de condição (desgaste efetivo w = max(desgaste abrasivo, dano de fadiga))
| Condição | Faixa de w |
|---|---|
| Novo | < 0,05 |
| Bom | 0,05 a < 0,50 |
| Desgastado | 0,50 a < 0,85 |
| Crítico | 0,85 a < 1,00 (opera, com alerta) |
| Inoperante | ≥ 1,00 (não opera até reparo/substituição) |

## Taxa de desgaste abrasivo (fração da vida por segundo)
r = (1/vida) · carga · velocidade · f_temp · f_atrito · f_estrutural · dificuldade · (0,5 / resistência_material) / qualidade

- **carga, velocidade**: razões em relação ao nominal; lineares (lei de Archard: desgaste ∝ carga normal × distância). Sem carga ou sem movimento, nenhum desgaste: máquina parada não se desgasta.
- **f_temp**: 1 até 0,5·Tmax; depois 1 + 9x², x = (T − 0,5Tmax)/(0,5Tmax) limitado a 1,5 (10× em Tmax; máx. 21,25×). Gameplay.
- **f_atrito**: 1 + 4·(1 − lubrificação). A seco = 5×. Gameplay.
- **f_estrutural** (estado do Módulo 09): nominal 1, atenção 1,5, crítico 3, falha 5. Gameplay.
- **resistência_material**: índice `wear_resistance` do Módulo 07 (piso 0,05); ferro (0,5) é a referência da vida de projeto.
- **qualidade**: 0,25 a 4; 2 = vida dupla.
- **dificuldade**: `SimulationDifficulty.wearMultiplier` (Módulo 03).
- Vida de projeto é definida por tipo de componente (`WearProfile`, 60 s a 10⁹ s). Deve ser longa para não exigir manutenção constante.

## Fadiga
O dano de fadiga (Módulo 09) entra como incremento por passo, acumula até 1 e NÃO é reparável: componente com fadiga esgotada precisa ser substituído.

## Manutenção
- `repair(estado, redução)`: reduz o desgaste abrasivo (nunca abaixo de 0); fadiga e tempo de operação ficam.
- `replace()`: componente novo.
- `estimateRemainingSeconds`: diagnóstico de vida restante às condições atuais (não inclui fadiga).
- `efficiencyMultiplier`: 1 − 0,3·w² (≥ 0,7 até w < 1), 0 quando inoperante.

## Persistência
`WearState` (desgaste, fadiga, tempo de operação) é validado ao ser lido (`fromStored`) e gravado/lido em NBT por `WearStateNbt`, para uso dentro de `PersistentBlockEntity`.

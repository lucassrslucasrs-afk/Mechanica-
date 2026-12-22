# Grandezas elétricas (Módulo 16)

## Unidades (SI) e fórmulas
| Grandeza | Unidade | Relação |
|---|---|---|
| Tensão V | V | V = R·I |
| Corrente I | A | I = V/R |
| Resistência R | Ω | R = V/I; série ΣRᵢ; paralelo 1/R = Σ1/Rᵢ |
| Potência P | W | P = V·I = I²R = V²/R |
| Energia E | J | E = P·t |
| Carga Q | C | 1 Ah = 3600 C; E = Q·V; Q = E/V |
| Condutor | Ω | R = L/(σ·A), σ em S/m (do Módulo 07: cobre 5,96·10⁷, ferro 10⁷) |

`ElectricalMath` concentra as funções; os nomes dos parâmetros trazem a unidade (`voltageVolts`, `currentAmperes`, `resistanceOhms`...). Resistência nula é indefinida em `current`: curtos-circuitos usam o modelo de fonte real.

## Fonte real (`SourceModel`)
Equivalente de Thevenin: força eletromotriz E em série com resistência interna r; V_terminais = E − r·I; corrente de curto E/r.

## Circuito série (`SeriesCircuit`): fonte − linha − carga
- Carga resistiva: I = E/(r + R_linha + R_carga).
- Carga de potência constante (máquinas): E·I − Rs·I² = P, ramo estável (menor corrente). Se P > E²/(4·Rs) não existe solução: **colapso de tensão**; a solução reporta o ponto de máxima transferência com `demandMet = false`.
- Máxima transferência de potência: R_carga = Rs, com eficiência de 50 %.
- Conservação: E·I = P_carga + I²·r + I²·R_linha, em todos os casos testados.
- `CircuitSolution`: corrente, tensão e potência na carga, potência da fonte, perdas na fonte e na linha, eficiência.

## Consequência de projeto
A mesma potência por uma linha com 10× a tensão perde ~100× menos (I²R): é o motivo dos transformadores do Módulo 20. Linhas mais longas ou finas perdem mais (testado).

## O que não é isto
Não há "barra de energia": a energia armazenada (J) é distinta da potência (W) e da tensão/corrente. Redes com vários nós (Módulo 17), geradores (18), baterias (19) e proteção (20) usam estas grandezas.

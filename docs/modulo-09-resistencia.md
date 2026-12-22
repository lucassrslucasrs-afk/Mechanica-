# Resistência e comportamento estrutural (Módulo 09)

## Modelo (determinístico, sem falhas aleatórias)
Membro = material (`PhysicalProperties`) + seção circular maciça de raio r + modo de falha da categoria.

| Grandeza | Fórmula | Unidade |
|---|---|---|
| Força axial total | F = F_ext + m·g (g = 9,80665) | N |
| Tensão axial | σ = F / (π r²) | Pa |
| Tensão de torção | τ = T / (π r³ / 2) | Pa |
| Tensão equivalente (von Mises) | σ_eq = √(σ² + 3τ²) | Pa |
| Derating térmico d(T) | 1 até 0,5·Tmax; cai a 0,5 em Tmax; cai a 0 em 1,25·Tmax | — |
| Resistência efetiva | R = tração × 10⁶ × d(T) | Pa |
| Fator de segurança | FS = R / σ_eq (∞ sem carga; 0 se d = 0) | — |
| Limite de fadiga | Se = 0,5 · R | Pa |
| Vida em fadiga | N = 10⁶ · (Se/σ)⁸ ciclos (σ > Se) | ciclos |
| Dano de fadiga (Miner) | D = ciclos / N, acumulado; D ≥ 1 esgota | — |
| Ciclos de rotação | rpm/60 × segundos | — |

## Estados e sinais
- NOMINAL: FS ≥ 2,0 · CAUTION: 1,5 ≤ FS < 2,0 · CRITICAL: 1,0 ≤ FS < 1,5 · FAILURE: FS < 1,0.
- Temperatura acima de Tmax: alerta OVERTEMPERATURE e estado no mínimo CRITICAL; em 1,25·Tmax a resistência é nula (FAILURE).
- Fadiga: D ≥ 0,5 alerta FATIGUE_ADVANCED (CAUTION), D ≥ 0,8 CRITICAL, D ≥ 1 FAILURE.
- O estado final é o PIOR entre estático, térmico e fadiga. Alertas aparecem antes da falha à medida que a carga sobe (testado por varredura de carga).

## Comportamento de falha (por categoria, definido pelo chamador)
BREAK (rompe), SLIP (escorrega, sem destruição), SEIZE (trava), LEAK (vaza), BURN_OUT (queima). Só é retornado quando o estado é FAILURE.

## O que é físico e o que é gameplay
- Tensões e fórmulas de resistência dos materiais são clássicas (axial, torção, von Mises).
- Aproximações de gameplay: derating térmico, expoente 8 e vida de referência 10⁶ da curva S-N, limite de fadiga = 50 % da resistência, limiares de FS e de dano.
- Usa a resistência à TRAÇÃO como limite último (não há limite de escoamento nos dados).

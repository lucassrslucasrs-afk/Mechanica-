# Componentes industriais (Módulo 08)

## Tipos e características de categoria
| Tipo | Domínio | Conexões | Falha | Vida de projeto (h, gameplay) |
|---|---|---|---|---|
| Rolamento | mecânico | extremidades do eixo | trava | 20 |
| Mancal (de deslizamento) | mecânico | extremidades do eixo | trava | 20 |
| Eixo | mecânico | extremidades do eixo | rompe | 100 |
| Engrenagem | mecânico | todas as faces | rompe | 40 |
| Correia | mecânico | laterais | escorrega | 15 |
| Polia | mecânico | todas as faces | rompe | 60 |
| Corrente | mecânico | laterais | rompe | 30 |
| Mola | mecânico | extremidades do eixo | rompe | 25 |
| Pistão | mecânico | extremidades do eixo | rompe | 30 |
| Válvula | fluido | extremidades do eixo | vaza | 40 |
| Condutor | elétrico | todas as faces | queima | 200 |
| Isolador | elétrico | extremidades do eixo | queima | 200 |
| Reservatório | fluido | todas as faces | vaza | 200 |

Conexões: `AXIAL_ENDS` (2 faces ao longo do eixo), `RADIAL_SIDES` (4 faces laterais) e `ALL_FACES`, dado o eixo de orientação do componente.

## Instância (`ComponentSpec`)
Tipo + material (`PhysicalProperties`) + seção circular + qualidade (0,25 a 4). Capacidades nominais derivadas, onde FS = 2,0:
- torque nominal = (tração/2/√3) · π r³/2
- força axial nominal = (tração/2) · π r²

## Passo de simulação (`ComponentSimulator.step`)
1. Avalia a resistência com o dano de fadiga acumulado (Módulo 09).
2. Calcula a fadiga do passo (ciclos = frequência × dt) e a razão de carga = tensão equivalente / tensão nominal.
3. Avança o desgaste (Módulo 10) com o estado estrutural, a dificuldade e a qualidade.
4. Resultado: novo estado, avaliação, eficiência (1 − 0,3w²) e se o componente é operável (sem falha estrutural e não inoperante).

## Aproximações
- Para condutor, válvula e reservatório a seção circular é aproximação; os limites elétricos e de pressão próprios virão nos Módulos 17 e 24.
- Vidas de projeto são valores de gameplay.

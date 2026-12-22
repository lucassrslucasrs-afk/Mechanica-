# Combustão e fontes térmicas (Módulo 23)

Pacote `com.mechanica.thermal.combustion`.

## Energia dos combustíveis
E = tempo de queima vanilla × 0,05 s × 50 kW (`FuelSpec.VANILLA_FURNACE_WATTS`, valor de gameplay e único ponto de ajuste). A relação de valor entre os combustíveis continua a do jogo.

| Item | Ticks vanilla | Energia |
|---|---|---|
| Graveto | 100 | 0,25 MJ |
| Tábuas, troncos | 300 | 0,75 MJ |
| Carvão mineral ou vegetal | 1600 | 4 MJ |
| Vara de blaze | 2400 | 6 MJ |
| Bloco de carvão | 16000 | 40 MJ |
| Balde de lava | 20000 | 50 MJ |

`VanillaFuels` lê o tempo de queima do próprio jogo, então aceita qualquer combustível da fornalha, inclusive de datapacks e outros mods. O balde da lava volta para o slot.

## Queima
- Ar necessário: 1 kg por 3 MJ (aproximação de Thornton). Razão de ar λ = ar fornecido / necessário.
- Fração queimada = min(1, λ); o resto sai como fumaça.
- Chama: T = T_ar + calor liberado / (vazão de gases × 1200 J/(kg·K)).
- Calor entregue: os gases são uma corrente que passa pelo corpo, G = `HeatTransferMath.coolantStream(vazão, c_p, U·A)`; Q = G·(T_chama − T_corpo).
- Balanço: combustível = entregue + chaminé + fumaça.

Exemplo com fornalha de 50 kW, U·A = 40 W/K e corpo a 700 K (chama / rendimento):

| Combustível | λ = 0,5 | λ = 1 | λ = 1,2 | λ = 2 |
|---|---|---|---|---|
| Carvão mineral | 2359 K / 39 % | 2558 K / 69 % | 2213 K / 62 % | 1486 K / 41 % |
| Carvão vegetal | 2383 K / 39 % | 2573 K / 69 % | 2223 K / 62 % | 1490 K / 41 % |
| Madeira e outros | 2118 K / 37 % | 2405 K / 66 % | 2102 K / 59 % | 1443 K / 39 % |
| Blaze | 2506 K / 40 % | 2644 K / 70 % | 2274 K / 63 % | 1510 K / 42 % |

## Lava
Não queima e não usa ar. Cede calor por contato, até 1400 K, e só gasta a energia que o corpo recebe.

## Operação
`FireboxControl(alimentação, ar)`, de 0 a 1. A alimentação define a taxa de consumo. `FireboxStatus` diz o que acontece: OFF, NO_FUEL, NO_AIR, BURNING, SMOKING, SOURCE_TOO_COLD, OVERHEAT_CUTOFF. A proteção corta na temperatura máxima e religa a 95 % dela (em K). Bloqueada, a fornalha não consome combustível.

## Uso
A cada intervalo: `firebox.heat(rede, corpo, segundos, controle, suprimento, T_ar)` e depois `rede.advance(segundos)`. A fornalha controla `setHeatPower` desse corpo; outra fonte no mesmo corpo deve usar `addHeat`.

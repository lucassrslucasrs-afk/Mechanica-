# Propriedades físicas dos materiais (Módulo 07)

## Escalas e unidades

| Propriedade | Chave | Unidade | Natureza do valor |
|---|---|---|---|
| Densidade | `density` | kg/m³ | SI |
| Dureza | `hardness` | Mohs equiv. | gameplay |
| Resistência à tração | `tensile_strength` | MPa | SI (ordem de grandeza) |
| Cond. térmica | `thermal_conductivity` | W/(m·K) | SI |
| Cond. elétrica | `electrical_conductivity` | S/m | SI |
| Calor específico | `specific_heat` | J/(kg·K) | SI |
| Temp. máx. operacional | `max_operating_temperature` | K | gameplay (não é ponto de fusão) |
| Resist. ao desgaste | `wear_resistance` | índice 0..1 | gameplay |

- **SI**: valor de referência de materiais reais (ordem de grandeza típica de manuais). Foram escritos de memória e **ainda não foram conferidos contra uma fonte citável**; revisar antes de considerá-los definitivos.
- **gameplay**: escala ou limite criado para o jogo (dureza em equivalente Mohs, índice de desgaste 0..1, temperatura operacional segura, que NÃO é o ponto de fusão).
- **Redstone** é fictícia: todas as suas propriedades são valores de gameplay.
- Madeira e carvão variam muito por espécie/tipo; os valores são representativos.
- A temperatura é guardada em Kelvin (K) nos dados; a interface converte.

## Valores iniciais (de `data/mechanica/mechanica/material/*.json`)

| Material | Densidade (kg/m³) | Dureza (Mohs equiv.) | Resistência à tração (MPa) | Cond. térmica (W/(m·K)) | Cond. elétrica (S/m) | Calor específico (J/(kg·K)) | Temp. máx. operacional (K) | Resist. ao desgaste (índice 0..1) |
|---|---|---|---|---|---|---|---|---|
| Ferro | 7870 | 4 | 350 | 80 | 1e+07 | 449 | 800 | 0.5 |
| Cobre | 8960 | 3 | 220 | 400 | 5.96e+07 | 385 | 600 | 0.35 |
| Ouro | 19320 | 2.5 | 120 | 315 | 4.1e+07 | 129 | 900 | 0.2 |
| Diamante | 3510 | 10 | 2800 | 2200 | 1e-13 | 509 | 900 | 1 |
| Carvão | 1300 | 1.5 | 5 | 0.3 | 1 | 1260 | 550 | 0.1 |
| Madeira | 700 | 2 | 90 | 0.17 | 1e-13 | 1700 | 450 | 0.15 |
| Pedra | 2700 | 6 | 15 | 2.5 | 1e-07 | 790 | 800 | 0.45 |
| Redstone | 2500 | 1 | 5 | 1 | 1e+06 | 800 | 700 | 0.1 |

## Faixas válidas (validadas ao carregar o datapack)

| Chave | Mínimo | Máximo |
|---|---|---|
| `density` | 1.0 | 30000.0 |
| `hardness` | 0.0 | 10.0 |
| `tensile_strength` | 0.0 | 20000.0 |
| `thermal_conductivity` | 0.0 | 5000.0 |
| `electrical_conductivity` | 0.0 | 1.0e8 |
| `specific_heat` | 50.0 | 20000.0 |
| `max_operating_temperature` | 200.0 | 5000.0 |
| `wear_resistance` | 0.0 | 1.0 |

Se qualquer propriedade física estiver presente em um material, todas as oito devem estar.
Derivadas disponíveis em código: difusividade térmica α = k/(ρ·c) (m²/s) e capacidade térmica volumétrica ρ·c (J/(m³·K)).

# Fluidos e pressão (Módulo 24)

Pacote `com.mechanica.fluid`. Pressões absolutas em Pa, vazão mássica em kg/s.

## Fluidos por datapack
Registry `mechanica:fluid`, em `data/<namespace>/mechanica/fluid/<nome>.json`. Um fluido novo só precisa de um arquivo:

| Campo | Unidade | Observação |
|---|---|---|
| `phase` | | `liquid` ou `gas` |
| `translation_key` | | nome exibido |
| `fluids` | | fluidos do jogo ou tags representados (opcional) |
| `density` | kg/m³ | só líquidos |
| `molar_mass` | kg/mol | só gases |
| `viscosity` | Pa·s | dinâmica |
| `specific_heat` | J/(kg·K) | |
| `min_temperature`, `max_temperature` | K | fora disso o fluido mudaria de fase ou se degradaria |

Embutidos: água, lava e ar. Valores representativos, escritos sem conferência contra uma fonte citável; os da lava variam muito na natureza. Um balde equivale a 1 m³, ou seja, 1000 kg de água.

## Reservatórios (`TankSpec`)
- **Aberto**: p = p_atm + ρ·g·h na base.
- **Fechado com líquido**: o ar preso é comprimido, p = p_atm·V/(V − V_líq) + ρ·g·h.
- **Gás**: p = m·R·T/(M·V).
- **Junção**: encontro de tubos, sem volume.
- **Contorno**: lago, rio ou atmosfera, com pressão e temperatura fixas e tamanho ilimitado.

Vazio ou cheio, um reservatório aberto passa a se comportar como junção: não transborda nem admite ar.

## Tubos (`PipeSpec`)
Perda de Darcy-Weisbach com fator de atrito de Churchill (laminar, transição e turbulento): Δφ = s·(f·L/D + K)·ṁ².
- Líquidos: φ = p + ρ·g·z, s = 1/(2ρA²).
- Gases (isotérmico): φ = p², s = R·T/(M·A²).
- Válvula: perda extra 1/a² − 1, com a = fração aberta. Fechada, separa a rede.
- Retenção: só deixa passar no sentido da ligação.
- Bomba (só líquidos): Δp = Δp_máx·(n² − (Q/Q_máx)²), n = fração da rotação. Potência no eixo = Δp·Q/η.

Um trecho reto de vários blocos deve entrar como um único tubo com o comprimento somado.

## Solução
Euler implícito em passos de até 0,25 s. A cada passo, a conservação de massa em todos os nós é resolvida por Newton com busca em linha, reaproveitando o `SpdSolver`. O problema é convexo, então a solução é única. A massa nova sai das vazões: o que deixa um nó entra no outro. `unconvergedSteps()` conta passos sem convergência e deve ficar em zero.

Só o agrupamento afetado por uma mudança é remontado. Abaixo de 10⁻⁶ kg/s ele deixa de ser calculado.

## Temperatura
O fluido carrega m·c·T e se mistura em cada nó. `FluidHeatExchange` troca calor com um corpo da `ThermalNetwork` pela solução exata dos dois corpos.

# Vapor e sistemas térmicos industriais (Módulo 25)

Pacote `com.mechanica.thermal.steam`. Pressões absolutas em Pa.

## Água e vapor (`SteamMath`)
- Pressão de saturação: IAPWS-IF97, região 4 (conferida com os valores de verificação publicados).
- Líquido: 1000 kg/m³ e 4186 J/(kg·K), constantes.
- Vapor: gás ideal, 2000 J/(kg·K).
- Calor latente: diferença entre as entalpias, 2,257 MJ/kg a 100 °C. Diferença para as tabelas até 9 % entre 300 e 500 K.

## Vaso (`SteamVessel`)
Serve de caldeira e de condensador. Guarda só massa e energia; temperatura, pressão e quantidade de vapor saem do equilíbrio. Ferver, condensar e superaquecer não têm regras próprias. Não há ar dentro: frio, o vaso fica em vácuo.

- `feedWater`, `feedFrom` (rede de fluidos), `pumpWaterTo` (retorno do condensado), `drainWater`.
- `exchange`: calor com um corpo da `ThermalNetwork`. Na caldeira, usar `wettedConductance`: com pouca água, a parede descoberta troca só 3 % e o metal superaquece.
- `coolWithStream`: água corrente do condensador.
- `protect`: válvula de alívio e ruptura; chamar uma vez por intervalo.

`VesselStatus`: RUPTURED, OVERPRESSURE, RELIEVING, LOW_WATER, NO_PRESSURE, NORMAL.

## Proteções
1. `PressureRegulator` reduz a fornalha perto da pressão desejada.
2. A válvula de alívio abre na pressão ajustada e fecha a 93 % dela.
3. Sem alívio, há o estado de sobrepressão e depois a ruptura, na pressão definida em `VesselSpec`. Nada é aleatório.
4. A turbina corta o vapor acima da rotação máxima e religa a 90 %.

## Turbina (`SteamTurbine`)
- Vazão: ṁ = K·√(p₁² − p₂²)/√T₁ (Stodola).
- Potência ideal: ṁ × queda isentrópica.
- Eixo: `TorqueSource` do Módulo 13, com melhor rendimento na metade da rotação a vazio.
- O que não vira trabalho segue no vapor de escape, para o condensador ou a atmosfera.

Com a rede mecânica, a cada tick: `run(..., ω do nó, ...)`, depois `setInputPower(nó, passo.inputWatts())` e `advance`. O trabalho retirado do vapor usa a rotação do início do tick; em regime a diferença para o eixo some.

## Exemplo de usina (teste automático)
Fornalha de até 300 kW, caldeira de 1 m³, turbina de 0,07 kg/s e condensador com 5 kg/s de água a 290 K, em regime: 249 kW de carvão, 28,4 kW no eixo (11,4 %), 1528 RPM, 0,92 MPa. Consome um carvão a cada 16 s.

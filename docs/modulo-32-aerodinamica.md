# Aerodinâmica (Módulo 32)

Pacote `physics.aero`. Modelos simplificados em SI; o ar não é simulado em partículas.

## Peso dos veículos
`structureWeightPercent` (`weightPercent` em `mechanica-server.toml`, padrão **10**): um bloco dentro de uma estrutura móvel pesa 10 % do bloco maciço. É um ajuste de gameplay escolhido porque, com o peso real, nada voaria (Módulo 31). Vale para estruturas montadas depois da mudança. A outra metade da decisão, motores mais potentes nas eras avançadas, fica para os Módulos 38, 40 e 54.

Potência para pairar com o novo peso (o que pesava 20 t passa a 2 t): 252 kW com rotor de 9 m, 151 kW com 15 m. Um avião precisa de bem menos que isso.

## Perfil (`Airfoil`)
- Sustentação linear até o estol, com inclinação 2π·AR/(AR + 2). Depois vira placa plana, com transição suave. Vale para qualquer ângulo.
- Arrasto = atrito + C_L²/(π·0,85·AR).
- `flat` (estol a 12°) e `cambered` (sustenta com ângulo zero).

## Superfície (`LiftingSurface`)
A força usa a velocidade do ar no próprio ponto, já com o giro do corpo e o vento. Por isso a cauda estabiliza e amortece sem regra especial.

## Arrasto dos blocos (`BodyDrag`)
Área de referência = silhueta vista de cada lado; só o primeiro bloco de cada coluna pega vento. Coeficiente 0,75 no lado do vento e 0,35 no lado oposto. Até 16 painéis por lado, o que também freia a rotação. Já ligado ao `StructureManager`, com a densidade do ar pela altitude.

## Estabilidade (`StabilityAnalysis`)
Desvia o veículo 1° e mede o momento: rigidez em arfagem e guinada e margem estática. Serve para um painel avisar que a cauda está pequena ou o peso está atrás.

Exemplo: 10 t com 60 m² de asa curva estola a cerca de 43 m/s (155 km/h). Mais asa ou menos peso reduz esse valor.

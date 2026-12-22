# Relatório — Módulo 16 (Grandezas elétricas) — início da Etapa 04

## Entregue
`ElectricalMath`, `SourceModel`, `SeriesCircuit`, `CircuitSolution` em `physics.electrical`. Fórmulas e escopo: `docs/modulo-16-grandezas-eletricas.md`.

## Verificado (executado)
- `javac 21 -Xlint:all` sem avisos; 161 testes (Módulos 01–16) com shim mínimo de JUnit: 161/161. Novos (10): fórmulas fundamentais e conversões (1 kWh = 3,6e6 J; 12 V × 100 Ah = 4,32e6 J); identidades P = VI = I²R = V²/R em uma grade de valores; série, paralelo e resistência de fio (100 m de cobre com 1 mm² = 1,678 Ω; escala com comprimento e seção); circuito resistivo com valores exatos (2,4 A, 10,8 V, 25,92 W, 90 % de eficiência) e conservação de energia; máxima transferência de potência (72 W, 50 % de eficiência); corrente sobe e tensão cai quando a resistência da carga cai; carga de potência constante coincide com a solução resistiva, colapsa acima do limite entregando o máximo; perdas na linha ~126× menores com 10× a tensão (>100×, pois a queda na linha eleva a corrente no caso de baixa tensão) e ≈ 100× quando as perdas são pequenas; linhas mais longas perdem mais; entradas inválidas.
- Dois erros meus no teste, corrigidos: o intervalo esperado para a razão de perdas (95 a 110) ignorava a queda de tensão da linha no caso de 100 V (a razão real é 126,8, correta pela física); e uma asserção aritmética sem sentido, que removi.

## NÃO verificado
- Nada usa estas funções ainda; a ligação com os contratos de energia do Módulo 05 (`IEnergySource`/`IEnergyConsumer` em joules e watts) virá com as redes (17) e os geradores (18).
- Os módulos que dependem do NeoForge (01–06 e partes de 08–10) seguem sem build real.

## Limitações
- Corrente contínua e regime permanente; sem reatância, indutância, capacitância nem corrente alternada.
- Circuito série de um só ramo; redes com vários nós e malhas vêm no Módulo 17.
- Resistência independente da temperatura (o coeficiente de temperatura dos condutores não está modelado).
- Curto-circuito só via resistência interna da fonte; disjuntores e fusíveis no Módulo 20.

# Relatório — Módulo 09 (Resistência e comportamento estrutural)

## Observação de ordem
O Módulo 08 (componentes industriais) foi pulado a pedido; o 09 foi desenhado independente dele (recebe material, geometria e carga como entrada), então não haverá retrabalho. O 08 continua pendente.

## Entregue
`CircularSection`, `LoadCase`, `StructuralMember`, `StrengthCalculator`, `StructuralAssessment`, `StructuralStatus`, `StructuralWarning`, `FailureMode`, mais `physics.Constants` (gravidade padrão). Modelo e equações em `docs/modulo-09-resistencia.md`.

## Verificado (executado)
- `javac 21 -Xlint:all` na parte sem Minecraft: sem avisos.
- 56 testes (Módulos 01–09) com shim mínimo de JUnit: 56/56. Novos (12): torção contra cálculo manual (σ_eq ≈ 110,3 MPa, FS ≈ 3,17), limite axial = área × resistência, massa suportada vira peso, sinais ignorados, sem carga = FS infinito, varredura de carga (FS nunca sobe; estados nunca melhoram; CAUTION e CRITICAL aparecem antes de FAILURE), âncoras do derating térmico e monotonicidade, superaquecimento, curva S-N e Miner (N ≈ 39 018 ciclos a 75 %), fadiga acumulada governando o estado, modo de falha por categoria, entradas inválidas.

## NÃO verificado
- Nada aqui depende do NeoForge, mas nenhum componente do jogo usa o cálculo ainda (não existem componentes/máquinas).
- Compilação/execução dos Módulos 01–06 que dependem de NeoForge continua pendente.
- Os coeficientes de gameplay (derating, expoente S-N, limiares) não foram calibrados com jogo real.

## Limitações
- Só seção circular maciça; sem flexão, flambagem, concentração de tensão nem tensão de contato (engrenagens, rolamentos) — virão com o Módulo 08 conforme o tipo de componente.
- Fadiga com amplitude constante e sem tensão média; o dano acumulado precisa ser persistido pelo componente (Módulo 10 / `PersistentBlockEntity`).
- Resistência à tração usada como limite último; sem escoamento/deformação plástica.

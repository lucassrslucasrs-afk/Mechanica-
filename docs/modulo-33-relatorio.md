# Relatório — Módulo 33 (Asas e superfícies de controle)

Feito a pedido do usuário antes da aprovação da Etapa 06 no jogo.

## Entregue
`WingBlock`, `WingStrip`, `WingBuilder`, `ControlSurface`, `PilotInput`, `FlightAxes`, `StabilityAssist`, `FlightControls`. Em código anterior: `Airfoil.deflected` e `LiftingSurface.withAirfoil`.

Dependências: Módulos 28, 31 e 32.

## Verificado (executado)
- 440 testes com shim mínimo de JUnit e substituto da JOML: 440/440 (11 novos): área, centro e alongamento; equivalência das 24 orientações; metades unidas pela fuselagem; asa em delta; amortecimento de rolagem; eficácia e limite do atuador; papéis pela geometria; sentido de cada comando; velocidade do atuador; avião de blocos com motor que inclina, faz curva para o lado certo e nivela; limite da assistência; persistência; entradas inválidas.

## NÃO verificado
- Build e execução com o NeoForge real.
- Não existe bloco de asa nem de superfície móvel, e nada disso está ligado ao `StructureManager` ainda: falta quem pilote (Módulo 35).

## Limitações
- Só superfícies nos eixos da grade: sem diedro nem asa enflechada em ângulo, a não ser em degraus.
- Asas em planos diferentes (biplano) não interferem uma na outra.
- Deflexão de flape só muda a curvatura; não há aumento de sustentação máxima separado.

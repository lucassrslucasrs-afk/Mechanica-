# Geradores e conversão (Módulo 18)

## Princípio
Um gerador só converte; não cria energia. Todos os modelos recebem uma potência (ou rotação) de entrada: com entrada nula a saída é nula.

## `ConversionModel`: conversor genérico (térmica → elétrica, química → térmica, mecânica → elétrica, fontes futuras)
Perdas: P_perda = P_fixa + a·P_saída + c·P_saída², com P_entrada = P_saída + P_perda.
- Parâmetros: potência nominal, eficiência nominal, fração de perdas fixas, **parcela quadrática** das perdas restantes (1 = máquinas elétricas, com eficiência máxima em carga parcial; 0 = máquinas térmicas, com eficiência crescente com a carga), potência de pico e **limiar de partida** (entrada mínima).
- `convert(entrada)` devolve entrada usada, saída, perdas e potência não aproveitada (`curtailed`) por limite de operação. A saída nunca excede a entrada nem o pico; entrada abaixo do limiar ou das perdas fixas não gera nada.

## `DcGenerator`: gerador de corrente contínua
- E = k·|ω|; torque oposto ao eixo = k·I + T_Coulomb + b·|ω|; potência mecânica = E·I + atrito·ω.
- Sem rotação não há EMF (`sourceModel` vazio). A saída elétrica entra na rede como `SourceModel(E, r_armadura)` do Módulo 16/17.
- `equivalentMechanicalLoad(R_série)`: para circuitos resistivos, o gerador é uma carga mecânica de amortecimento viscoso k²/R_série mais o atrito, compatível com a rede mecânica do Módulo 14.
- Estados: IDLE, RUNNING, OVERLOAD (corrente acima da nominal), OVERSPEED (acima de `maxRpm`).

## `PowerPlant`: grupo gerador (cruza os domínios mecânico e elétrico)
Fonte de torque (`TorqueSource`) → caixa (`Transmission`, razão e eficiência) → gerador → linha → carga (resistiva ou de potência constante). Resolve em regime permanente a velocidade em que o torque entregue ao eixo do gerador iguala o torque que ele opõe, e este depende da corrente do circuito. Com várias raízes (carga de potência constante) escolhe a de maior velocidade, a estável. Sem potência na fonte de torque, ou se o atrito de partida não for vencido, não há rotação nem saída.

Cadeia de conservação (testada em 80 combinações de razão, eficiência, atrito e carga):
motor × η_caixa = eixo do gerador = E·I + atrito; E·I = carga + perda na armadura + perda na linha.

## Escopo
Este módulo resolve o grupo gerador isolado. O acoplamento iterativo geral entre a rede mecânica (Módulo 14/15) e a rede elétrica (Módulo 17), com vários geradores, será feito quando houver blocos, e as proteções ficam no Módulo 20.

# Torque e potência (Módulo 13)

## Relações
- P = T × ω (W, com T em N·m e ω em rad/s); T = P/ω (recusa |ω| ≈ 0); E = P × t.

## Fonte de torque (`TorqueSource`)
Curva linear torque-velocidade com limite de potência:
- curva(ω) = stall × (1 − ω/ω_vazio) (stall se ω ≤ 0; 0 a partir de ω_vazio)
- s = clamp(P_entrada / P_entrada_nominal, 0, 1)
- T(ω) = min( s × curva(ω), η × P_entrada / ω )

Garantias testadas: sem potência de entrada o torque é ZERO, inclusive com o rotor travado, e a potência mecânica entregue nunca excede η × P_entrada (varredura de potência × velocidade). Não existe potência sem fonte.

## Carga (`LoadProfile`)
T_exigido(ω) = T_estático + b·ω + c·ω². O torque estático é também o torque de partida.

## Ponto de operação (`DriveSolver`)
Resolve em regime permanente o ω em que torque disponível = exigido (bisseção; raiz única porque o disponível decresce e o exigido cresce).
- UNPOWERED: sem potência de entrada.
- STALLED: o torque disponível em ω = 0 não vence o de partida.
- NORMAL: torque de equilíbrio ≤ torque nominal.
- OVERLOAD: torque de equilíbrio > nominal (razão informada).
- Resultado: ω, torque, potência mecânica, potência de entrada (= mecânica/η), razão de sobrecarga e margem de partida.

## Transmissão
- `Transmission(razão, η)`: razão = ω_entrada/ω_saída (negativa inverte o sentido). Fluxo normal: P_saída = η·P_entrada e T_saída = T_entrada·razão·η. Fluxo reverso (carga acelerando a entrada): P_saída = P_entrada/η. Há perda nos dois sentidos.
- `TransmissionLimits(T_máx, P_máx)`: limita o torque a min(T_máx, P_máx/|ω|) e informa se limitou. Efeito destrutivo do excesso: Módulo 09.

## Aproximações
Curva linear (motor de corrente contínua), eficiência constante e regime permanente. A dinâmica de partida e parada usa α = τ/J (Módulo 12) e a inércia/atrito detalhados do Módulo 15.

# Relatório — Módulo 13 (Torque e potência)

## Entregue
`MechanicalPower`, `TorqueSource`, `LoadProfile`, `DriveSolver` + `OperatingPoint` + `OverloadStatus`, `Transmission`, `TransmissionLimits` em `physics.power`. Modelo: `docs/modulo-13-torque-potencia.md`.

## Verificado (executado)
- `javac 21 -Xlint:all` sem avisos; 119 testes (Módulos 01–13) com shim mínimo de JUnit: 119/119. Novos (10): P = T·ω (628,3 W a 100 N·m e 60 RPM) e T = P/ω; sem potência de entrada não há torque; P_mecânica ≤ η·P_entrada em varredura completa (para dois motores); ponto de operação contra solução analítica (carga viscosa: ω = 66,667 rad/s; carga constante: 60 e 50 rad/s); sobrecarga (razão 1,25), travado e sem alimentação; operação limitada por potência (ω = 56,25 rad/s, exatamente 450 W); mais potência de entrada nunca reduz a velocidade; transmissão conserva potência com perdas nos dois sentidos, inversão de sentido; limites de torque e de potência; parâmetros inválidos.
- Erros meus nos testes, corrigidos: (1) o teste de "potência limitada" usava um motor em que o limite de potência nunca atua (pico da curva 250 W < 900 W), e a alimentação fraca simplesmente não partia a carga, o que é o comportamento correto do modelo; reescrevi com um motor em que o limite realmente atua e o teste agora verifica isso; (2) uma asserção sobre o reversor estava confusa e foi simplificada.

## NÃO verificado
- Nenhuma máquina usa o modelo ainda; as redes mecânicas são o Módulo 14 e a inércia/atrito o 15.
- Os módulos que dependem do NeoForge (01–06 e partes de 08–10) seguem sem build real.

## Limitações
- Curva torque-velocidade linear e eficiência constante (sem variar com a carga).
- Regime permanente: a partida dinâmica não é integrada aqui.
- Uma única fonte e uma única carga por solução; o compartilhamento de carga entre várias fontes numa rede é do Módulo 14.

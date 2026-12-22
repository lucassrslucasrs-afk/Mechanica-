# Rotação e velocidade (Módulo 12)

## Conversão obrigatória
ω = RPM × 2π / 60 (rad/s) e RPM = ω × 60 / (2π). Todo o estado interno usa rad/s; RPM só em configuração e interface (`Rotation`).

## Convenção de sinal
ω > 0: rotação positiva em torno do eixo pela regra da mão direita (anti-horária vista da extremidade positiva do eixo); ω < 0: sentido oposto. `RotationSense`: POSITIVE, NEGATIVE, STOPPED.

## Estado de um eixo (`ShaftState`)
- Ângulo (rad) sempre normalizado a [0, 2π) a cada passo, e ω com sinal.
- `advance(α, dt)` usa cinemática exata de aceleração constante: θ' = θ + ω·dt + ½·α·dt², ω' = ω + α·dt. O resultado não depende do tamanho do passo (testado: 1 passo de 3 s = 3000 passos de 1 ms).
- `reversed()` inverte o sentido instantaneamente mantendo o módulo e a fase (engrenagem inversora). Uma inversão realista por torque passa por zero: `AngularKinematics.timeToReverse`.
- Ponte para o Módulo 11: `omegaVector(eixo)` para `AngularMath` e `orientation(eixo)` (quaternion) para animação/renderização.

## Dinâmica
- α = τ_líquido / J (`AngularKinematics.angularAcceleration`).
- Energia cinética ½·J·ω².
- Tempo para parar e para inverter com |α| constante.

## Limites (`SpeedLimits`)
Limite em RPM por sentido (`maxForwardRpm`, `maxReverseRpm`); 0 proíbe o sentido (roda livre). `enforce(ω)` limita e informa se limitou; `fractionOfLimit` (1 = no limite, infinito se o sentido é proibido) alimenta alertas de sobrevelocidade.

## Precisão numérica
O ângulo é normalizado a cada passo. Teste de 1 000 000 passos a 1000 RPM (833 333,33… voltas): fase fracionária = 1/3 com erro < 1e-8. A conversão RPM ↔ rad/s mantém erro relativo < 1e-12 no intervalo testado (±5000 RPM).

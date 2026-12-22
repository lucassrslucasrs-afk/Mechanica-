# Relatório — Módulo 12 (Rotação e velocidade)

## Entregue
`Rotation` (conversões e normalização de ângulo), `RotationSense`, `ShaftState`, `AngularKinematics`, `SpeedLimits` em `physics.rotation`. Documentação: `docs/modulo-12-rotacao.md`.

## Verificado (executado)
- `javac 21 -Xlint:all`: sem avisos (JOML 1.10.5 no classpath, usado só nas pontes de vetor/quaternion).
- 107 testes (Módulos 01–12) com shim mínimo de JUnit: 107/107. Novos (10): fórmula ω = RPM·2π/60 nos dois sentidos e ida e volta em ±5000 RPM; sentidos e inversão; ângulo sempre em [0, 2π); aceleração constante exata e independente do passo; velocidade negativa; 1 000 000 passos a 1000 RPM mantêm a fase (erro < 1e-8); limites por sentido, incluindo sentido proibido; relações de dinâmica (α = τ/J, tempo de parada e de inversão, energia); ponte com vetor e quaternion.
- Dois erros encontrados pelos testes e corrigidos: `SpeedLimits.enforce` devolvia −0,0 quando o sentido reverso é proibido (agora devolve 0,0); e o meu substituto de JUnit não tinha a variante de `assertEquals` com mensagem (o JUnit real tem).

## NÃO verificado
- Nenhuma máquina, bloco ou rede usa essas classes ainda (redes são o Módulo 14).
- Os módulos que dependem do NeoForge (01–06 e partes de 08–10) seguem sem build real.

## Limitações
- Eixo único e aceleração constante por passo; sem folga (backlash), elasticidade de torção nem eixos flexíveis.
- Limites de velocidade só impõem o teto; consequências da sobrevelocidade (aviso, falha) são das máquinas e do Módulo 09.
- A convenção de sentido (positivo/negativo) ainda não foi ligada a faces de blocos no mundo; isso virá com as redes (Módulo 14).

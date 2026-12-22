# Matemática mecânica (Módulo 11)

## Decisão sobre bibliotecas
- **JOML (precisão dupla: `Vector3d`, `Quaterniond`, `Matrix3d`)**: usada para vetores, matrizes, quaternions e transformações. Já acompanha o Minecraft; não foi reimplementada nenhuma operação que ela oferece.
- **Próprio (pequeno e sem dependências)**: integradores numéricos, cinemática/dinâmica angular de corpo rígido e referenciais, que o JOML não oferece.
- Para os testes unitários o `build.gradle` declara `testImplementation 'org.joml:joml:1.10.5'` (em execução a versão vem do Minecraft; a versão exata embutida no 1.21.1 não foi confirmada, os testes passaram com 1.10.5 e 1.10.8).

## Convenções
- Eixos do Minecraft: +X leste, +Y acima, +Z sul, tratados como sistema destro (regra da mão direita).
- Ângulos em rad, velocidade angular em rad/s (RPM ↔ rad/s é o Módulo 12), torque N·m, inércia kg·m².
- Um quaternion `q` rotaciona vetores do referencial LOCAL para o MUNDO. `Frame`: `toParent(p) = q·p + posição`.
- `Quaterniond.integrate(dt, ωx, ωy, ωz)` do JOML interpreta ω no referencial do MUNDO (verificado por teste). Para ω no corpo, converte-se antes (`integrateOrientationBody`).
- Métodos com argumento de destino mutam e retornam esse objeto, para evitar alocação no tick.

## Conteúdo
| Classe | Função |
|---|---|
| `Integrators` | Euler semi-implícito (ordem 1), Velocity Verlet (ordem 2), RK4 escalar e vetorial (ordem 4) |
| `AngularMath` | integração de orientação (mundo/corpo), velocidade angular entre duas orientações, velocidade de ponto, tensores de inércia (diagonal validada, esfera, para o mundo), equações de Euler (α = I⁻¹(τ − ω × Iω)), energia cinética de rotação |
| `Frame` | referencial (posição + orientação): conversões local/pai, composição, inverso |
| `MathUtil` | tolerâncias, clamp, validação de finitude |

## Guia de escolha de integrador
- Semi-implícito de Euler: dinâmica por tick (barato, energia limitada em osciladores).
- Velocity Verlet: aceleração que depende só da posição.
- RK4: equações gerais, como o corpo rígido livre.

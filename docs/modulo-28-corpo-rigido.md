# Corpos rígidos e transformações (Módulo 28)

`physics.body` tem a física; `structures.body` liga com a grade de blocos. Unidades SI e convenções do Módulo 11.

## Massa (`MassProperties`)
Massa, centro de massa e tensor de inércia completo (3×3), nos eixos da grade. Cada bloco conta como um cubo homogêneo de 1 m: inércia própria m/6 mais o teorema dos eixos paralelos. `plus` e `minus` somam e retiram partes, como carga ou combustível.

Massa de um bloco (`MaterialBlockMass`): densidade do material do Módulo 07 × volume da forma. Sem material, a densidade é estimada pela dureza: 300 + 800·dureza, até 5000 kg/m³ (gameplay).

## Movimento (`RigidBody`)
- Estado: posição do centro de massa, orientação (quaternion unitário), velocidade e **momento angular** no mundo.
- Translação: exata para força constante no passo.
- Rotação: L ← L + τ·dt e ω = R·I⁻¹·Rᵀ·L. Sem torque, L não muda, e o efeito giroscópico aparece sozinho. A orientação avança pelo ponto médio (2ª ordem), em subpassos de até 0,05 rad.
- `applyForce` (com ponto de aplicação), `applyCentralForce`, `applyTorque`, `applyGravity`, `applyImpulse`. As forças valem para um passo.
- `setMass`: nenhum bloco muda de lugar nem de velocidade quando a carga muda.
- `toWorld`, `toLocal`, `velocityAt`.

Limites de segurança do jogo: 200 m/s e 50 rad/s. `limited()` avisa quando atuaram; nesse caso a energia não é conservada.

A gravidade é 9,80665 m/s². As entidades do Minecraft caem com uma aceleração bem maior; o fator de `applyGravity` permite ajustar.

## Da grade para o corpo e de volta (`StructureBody`)
- `create`: corpo parado, exatamente onde os blocos estavam.
- `align`: posição e giro da grade mais próximos, com o erro de ângulo e de posição. O resultado vai direto para `StructureAssembler.disassemble`. Quem chama decide o erro aceitável.

## Persistência
`BodyState` (13 números) e `BodyStateNbt`, com validação de valores não finitos, orientação não unitária e posição fora do mundo.

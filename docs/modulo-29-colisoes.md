# Colisões (Módulo 29)

Pacote `com.mechanica.physics.collision`.

## Avaliação de bibliotecas externas (dezembro de 2026)
| Biblioteca | Licença | Manutenção | Natureza |
|---|---|---|---|
| [Jolt JNI](https://github.com/stephengold/jolt-jni) | MIT | ativa (versão de julho de 2026 no Maven) | C++ via JNI, um arquivo nativo por sistema |
| [Libbulletjme](https://github.com/stephengold/Libbulletjme) | BSD 3 cláusulas; Bullet é zlib | ativa; já usada em mods como o DynamX | C++ via JNI, um arquivo nativo por sistema |
| [JBullet](https://github.com/stephengold/jbullet) | zlib | porte do Bullet 2.72, de 2008; há um fork publicado | Java puro |

**Decisão: solucionador próprio em Java.**
- As duas boas opções exigem distribuir e carregar arquivos nativos para cada sistema, e isso não pôde ser testado neste ambiente.
- A parte específica do Minecraft (blocos, faces cobertas, chunks, repouso) teria que ser escrita de qualquer forma.
- São poucos corpos grandes, e não milhares de pequenos, que é onde o código nativo compensa mais.

O resto do mod só conhece `CollisionWorld`, `BodyShape` e `TerrainView`. Se o desempenho no jogo não bastar, a primeira alternativa a testar é a Jolt JNI, atrás dessas mesmas classes.

## Formas
Cada bloco é um cubo ou uma lista de caixas (laje, escada). Blocos internos são descartados. Cada caixa guarda quais faces estão expostas. Uma face coberta pelo vizinho não gera contato, e uma direção inclinada para ela também não: sem isso, um corpo tropeçaria na emenda entre dois blocos de um piso liso.

## Detecção
- Eixos separadores (6 faces e 9 pares de arestas) e recorte da face incidente.
- Contatos são antecipados conforme a velocidade, e o tick é dividido para nenhum ponto andar mais de 0,4 m entre duas detecções. Isso cobre até 32 divisões por tick.
- Contatos de mesma direção são reduzidos aos pontos extremos, que dão o mesmo apoio.

## Resposta
Impulsos sequenciais em subpassos de até 12,5 ms, com contato macio e relaxamento, aproveitando os impulsos do passo anterior. Atrito de Coulomb e restituição (só acima de 1 m/s). Tolerância de 5 mm de penetração. Ação e reação no mesmo ponto conservam os momentos linear e angular.

## Repouso e chunks
- Parado por 0,5 s e apoiado, o corpo adormece. Acorda com mudança de força, bloco alterado por perto (`onTerrainChanged`) ou outro corpo chegando.
- Encostado em chunk descarregado, fica congelado até ele carregar, e perde a velocidade.

## Entidades (`EntityCollision`)
Move uma caixa como a do jogador contra a estrutura em qualquer orientação: fica de pé em inclinações até 45°, desliza em paredes e em rampas mais íngremes. Devolve o ponto de apoio, que serve para carregar o jogador junto com o veículo (`RigidBody.velocityAt`).

## Uso por tick
`body.applyGravity(1)` e demais forças em cada corpo, depois `world.step(0.05)`.

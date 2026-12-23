# Módulo 42 — Atuadores e mecanismos de controle

Três blocos que mexem nos componentes físicos, por redstone, com a mão ou por outro sistema (capability `mechanica:actuator`).

**Vale o último comando.** Só a *mudança* do sinal de redstone conta, então o redstone, o jogador e os controladores do Módulo 44 podem usar o mesmo atuador.

| Bloco | O que faz | Redstone | Agachado, mão vazia |
|---|---|---|---|
| Embreagem | liga ou solta o eixo da saída | com sinal, solta | engata/solta |
| Variador de velocidade | 16 marchas, de ×0,25 a ×3,36; eficiência de 95% | cada nível (0–15) é uma marcha; 8 = igual à entrada | próxima marcha |
| Acionador | comanda a máquina em que está preso | conforme o modo | troca o modo |

Mão vazia mostra o estado. Para colocar um deles num eixo ou numa máquina, agache.

## Modos do acionador
- **Interruptor**: qualquer sinal liga, sem sinal desliga.
- **Ritmo** (só motores): 0 a 100% da potência.
- **Regulador de rotação** (só motores): mantém a rotação pedida, de 0 a 600 RPM (sinal 15 = 600). Clicar com pó de redstone pede a rotação atual; o pó não é gasto.

Sem nenhum comando, o acionador não mexe na máquina. Ao ser retirado ou trocar de modo, devolve o ritmo cheio.

## Física
- `ShaftGrid` ganhou `Transmission` (relação, eficiência, engate) por ponta de eixo. Usa a rede do Módulo 07; nada foi recalculado à parte.
- Engatar ou trocar de marcha conserva o momento angular: o motor perde rotação quando pega a carga. A energia nunca aumenta.
- Mais velocidade na saída significa menos torque, e o motor sente.
- O regulador é proporcional-integral, com 1% de tolerância para não ficar oscilando.

## Correspondência com o plano
| Item | Onde |
|---|---|
| Embreagens | bloco Embreagem |
| Controles de velocidade | bloco Variador |
| Interruptores, acionamentos, reguladores | bloco Acionador |
| Mecanismos de posicionamento | `Positioner`: percurso com tempo; usado pela embreagem, pelo variador e pelas válvulas |
| Válvulas, chave elétrica, bomba | **só na lógica** (`NetworkActuator`): ainda não há canos nem cabos |

## Arquitetura
- `api.machine.IControllable`, capability `mechanica:controllable`: liga/desliga e ritmo.
- `automation.actuator` (Java puro): `Positioner`, `NetworkActuator`, `SpeedRatio`, `MachineDrive`.
- `automation.minecraft`: `ShaftActuatorBlock(Entity)` comum à embreagem e ao variador; `AttachedBlock` comum ao sensor e ao acionador; `RedstoneInput`.
- O sensor (Módulo 41) deixou de mandar sinal para o próprio bloco medido, para uma embreagem com sensor não comandar a si mesma.

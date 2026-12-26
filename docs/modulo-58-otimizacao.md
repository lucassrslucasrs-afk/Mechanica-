# Módulo 58 — Otimização

**Regra:** calcular só o que mudou, na hora em que muda, e espalhar o que é periódico. A física continua a mesma.

Um tick do jogo dura 50 ms; o mod divide esse tempo com todo o resto.

## Medido
Fora do jogo, neste ambiente de testes. Num servidor os números mudam, a proporção deve ser parecida.

| Situação | Antes | Agora |
|---|---|---|
| Rede de 4000 eixos, uma máquina liga ou desliga a cada tick | 7,5 ms | 0,28 ms |
| Rede de 4000 eixos acelerando | 0,59 ms | 0,03 ms |
| Rede de 400 eixos, uma máquina liga ou desliga a cada tick | 0,82 ms | 0,07 ms |
| 10 veículos de 1200 blocos voando longe do chão | 14 ms | 0,1 ms |
| 10 veículos de 1200 blocos arrastando no chão | 40 ms | 28 ms |
| Rede em regime ou veículo parado | quase zero | quase zero |

## O que mudou
| Área | Mudança |
|---|---|
| Redes mecânicas | eixos ligados sem perdas são calculados como uma peça só; ligar uma carga não redescobre mais a rede inteira; o estado de cada eixo só é montado se alguém perguntar |
| Estruturas móveis | seções de mundo só com ar são puladas; perto do chão, os blocos do terreno ficam em fila na memória |
| Máquinas | "cabe na saída?" só é conferido de novo quando o inventário muda; aquecer ou avançar um lote não avisa mais os comparadores a cada tick |
| Receitas | o nome de cada ingrediente é lido uma vez, não a cada tentativa de um funil |
| Tarefas periódicas | sensores, painéis, armazéns, postos, reservatórios e esteiras trabalham em ticks diferentes, sem soluço uma vez por segundo |
| Tela | itens em esteiras são desenhados até `animationDistanceBlocks` (48 por padrão; antes, 64 fixo) |

### Na expansão dos veículos
Fora do jogo, 50 carros acelerando e freando, por tick:

| Situação | Antes | Agora |
|---|---|---|
| 50 carros | 7,9 ms | 2,9 ms |
| 50 carros com uma nave a 290 km/h por perto | 10 ms | 3,1 ms |
| 50 carros desligados e parados | 2,9 ms | quase zero |

Num servidor de verdade com dois jogos ligados, o tick inteiro com 50 carros andando caiu de 15,2 para 8,7 ms, e com 100, de 19,5 para 14,4 ms.

- **Rodas:** procuram o chão uma vez por tick, e não sete. O resultado é o mesmo.
- **Corpos depressa:** só obrigam os outros a passos menores se houver algo no caminho deles.
- **Parados:** desligados e em repouso, saem das contas até alguém mexer neles, um bloco mudar ou outro corpo encostar.
- **Contatos:** os que não chegam a se tocar são pulados.

## A precisão não caiu
O código antigo e o novo da rede mecânica foram comparados em milhares de redes sorteadas: 6 milhões de estados iguais. Nas redes com engrenagens que perdem energia, os valores finais são iguais; durante a aceleração pode haver diferença mínima, porque o cálculo antigo mudava de ponto de referência a cada troca de carga e o novo não.

## Opção removida
`offscreenSimulationIntervalTicks` existia na configuração desde o começo e **não fazia nada**. Foi retirada: simular mais devagar longe dos jogadores reduziria a precisão, e uma rede parada já não custa. O jogo corrige o arquivo sozinho.

## Se o servidor ficar lento
| Opção | Efeito |
|---|---|
| `tickBudgetMillis` (padrão 20) | teto da física dos veículos; ao passar dele, eles ficam em câmera lenta |
| `maxBlocks` (estruturas) | veículos menores |
| `warehouseBlocks` | armazéns menores |
| `maxNetworkNodes` | limite de eixos por mundo |

Para achar o culpado, use um medidor como o spark: `/spark profiler`.

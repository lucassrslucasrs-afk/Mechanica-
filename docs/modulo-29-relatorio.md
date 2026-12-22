# Relatório — Módulo 29 (Colisões)

## Entregue
- `physics.collision`: `Surface`, `CellBox`, `CellShape`, `TerrainView`, `BodyShape`, `CollisionWorld`, `EntityCollision` (públicas) e o núcleo de detecção e solução.
- `structures.minecraft.LevelTerrainView`: formas e atrito dos blocos do jogo.
- Em código anterior: `RigidBody` ganhou etapas separadas do passo e consultas usadas pelo solucionador; `step` se comporta como antes.

Modelo e avaliação de bibliotecas: `docs/modulo-29-colisoes.md`. Dependências: Módulos 11, 26, 27 e 28.

## Verificado (executado)
- `javac --release 21 -Xlint:all` sem avisos no código sem NeoForge.
- 394 testes com shim mínimo de JUnit e substituto da JOML: 394/394 (19 novos): 3000 pares de caixas contra amostragem de pontos; queda e repouso por 100 s; 20 blocos inclinados assentando; pilha de 5; viga em balanço; lajes; distância de frenagem; atrito estático e gelo; parede fina a 20, 80 e 200 m/s; quique; momento e energia em batidas; corpo parado empurrado; despertar; borda de chunk; entidades de pé, na parede e em rampas; estrutura de 1920 blocos.
- **Erros achados por teste e corrigidos**: corpos presos na emenda de pisos lisos; momento angular não conservado; quique fraco; corpo parado agindo como parede na batida; corpo na borda de chunk soltando antes da hora.
- `LevelTerrainView`: só sintaxe e tipos, contra stubs escritos de memória.

## Desempenho (medição informal, 2 núcleos, por tick, um corpo em movimento)
| Blocos | No chão, 3 m/s | No ar, 3 m/s | No ar, 20 m/s |
|---|---|---|---|
| 60 | 1,1 ms | 0,2 ms | 0,5 ms |
| 384 | 2,4 ms | 0,4 ms | 1,1 ms |
| 1920 | 7,8 ms | 1,0 ms | 2,8 ms |
| 12 800 | 37 ms | 6,5 ms | 13 ms |

No limite padrão (2048 blocos) uma estrutura arrastada no chão usa quase todo o orçamento padrão de 10 ms. Acima disso, passa. Parada, não custa nada.

## NÃO verificado
- Build e execução com o NeoForge e a JOML reais.
- `EntityCollision` com o movimento real do jogador, que é calculado também no cliente.

## Limitações
- Blocos que passam da própria célula, como cercas (1,5 de altura), só colidem dentro dela.
- Encaixe exato, como um bloco em um buraco de 1×1, pode prender por atrito.
- Sem dano por impacto, sem rodas e sem juntas entre corpos.
- Pares de corpos são testados todos contra todos: adequado para dezenas, não para centenas.
- O orçamento `tickBudgetMillis` ainda não é aplicado; fica para os Módulos 30 e 58.

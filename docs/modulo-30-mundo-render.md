# Renderização e integração com o mundo (Módulo 30)

## Quem faz o quê
| Parte | Onde | Função |
|---|---|---|
| `StructureManager` | servidor | dono das estruturas de um mundo: registro, física e entidades |
| `StructureSavedData` | disco | `data/mechanica_structures.dat`; os blocos moram só aqui |
| `StructureEntity` | os dois | imagem da estrutura; nunca é salva no chunk |
| `StructureNetwork` | servidor → cliente | blocos ao começar a ver; pose a cada tick em movimento |
| `StructureEntityRenderer` | cliente | desenha os blocos visíveis com os modelos do jogo |
| `StructureTracker`, `Rider` | os dois | colisão e transporte de jogadores e criaturas |

A física roda só no servidor. O cliente nunca envia estado de estrutura.

## Movimento suave
O cliente mostra a estrutura 2 ticks atrasada e interpola entre as poses. Se a rede falha, extrapola até 3 ticks e para. Em repouso, o servidor manda uma pose a cada 3 s.

## Recuperação após queda
Chunks e registro são salvos em momentos diferentes. Cada montagem ou desmontagem fica anotada até **dois** salvamentos completos do mundo. Se o jogo cair antes, ao abrir ele compara bloco por bloco com o mundo salvo:
- montada, mas o bloco ainda está no mundo: fica com o mundo;
- desmontada, mas o bloco não está no mundo: volta para a estrutura.

Um registro que não pode ser lido é regravado intacto.

## Orçamento
Se um passo custa mais que `tickBudgetMillis`, os ticks seguintes são pulados: as estruturas ficam em câmera lenta, e o servidor não trava.

## Comandos (operador, ou trapaças ligadas)
- `/mechanica structure assemble`: monta a partir do bloco para o qual você olha. O chassi une (hoje: blocos de slime e de mel).
- `/mechanica structure assemble connected`: leva tudo que se encosta, menos terreno.
- `/mechanica structure push <x> <y> <z>`: soma velocidade, em m/s, à mais próxima.
- `/mechanica structure disassemble`: desmonta a mais próxima.
- `/mechanica structure list`

## Roteiro de teste, em um mundo criativo NOVO
1. Construa no ar, com 3 blocos de altura, uma plataforma de slime 5×5 com alguns blocos em cima, um baú com itens e uma tocha.
2. Olhe para o slime e rode `assemble`. Esperado: ela vira uma estrutura e cai no chão.
3. Suba nela e rode `push 5 0 0`. Esperado: ela desliza e leva você.
4. Rode `disassemble`. Esperado: blocos de volta na grade, com os itens no baú.
5. Monte de novo, saia do mundo e entre. Esperado: a estrutura continua lá.
6. Monte perto de uma parede e empurre contra ela.

Anote qualquer erro do arquivo `run/logs/latest.log`.

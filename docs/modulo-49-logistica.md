# Módulo 49 — Distribuição e logística automatizada

Dois blocos fazem um armazém abastecer várias linhas de produção pela mesma rede de esteiras.

| Bloco | O que faz |
|---|---|
| Posto de abastecimento | preso a uma máquina ou baú, pede para manter um estoque de até 9 itens |
| Expedidor | preso ao armazém (ou a um baú), manda pela esteira da frente o que os postos pedem |

Nada é teleportado: cada pacote anda pelas esteiras até o posto que o pediu, na velocidade e com o peso do Módulo 46. O expedidor precisa de um eixo girando.

## Montagem
1. Prenda o **expedidor** na central de armazém e comece uma esteira na frente dele.
2. Ponha um **classificador** ou **distribuidor** em cada bifurcação.
3. Termine cada ramo num **posto** preso à máquina.
4. Clique no posto com os itens que a máquina usa.

## Uso
| | Posto | Expedidor |
|---|---|---|
| Clicar com itens | pede essa quantidade a mais em estoque | – |
| Tocha de redstone | apaga os pedidos | – |
| Mão vazia | mostra prioridade e estoque de cada item | mostra postos, pedidos e reserva |
| Agachado, mão vazia | prioridade 1, 2 ou 3 | reserva: 0, 1, 16, 64, 256 ou 1024 |
| Sinal de redstone | para de pedir | para de mandar |

O posto dá sinal de comparador conforme o pedido mais em falta: 15 = tudo em estoque.

## Como decide
- **Prioridade**: 1 é atendida primeiro. Entre iguais, quem está mais vazio; depois, o mais perto. Quando falta material, postos iguais dividem o que há.
- **Estoque**: conta o que já está na máquina **e o que está a caminho**, então não manda a mais.
- **Reserva**: o expedidor nunca deixa menos que ela na origem.
- **Rota**: o pacote sai com o destino marcado. Nas bifurcações, ele segue o caminho mais curto; os pacotes sem destino continuam seguindo o filtro ou o rodízio do bloco.
- **Fluxo**: só manda o que cabe no posto, para um cheio não entupir os outros.

## Correspondência com o plano
| Item | Onde |
|---|---|
| Rotas | destino no pacote, `RouteSearch` |
| Prioridades | posto |
| Filtros | pedidos do posto; classificador |
| Controle de fluxo | redstone, limite pelo que cabe |
| Distribuição | ordem por falta; distribuidor |
| Regras de abastecimento | pedidos do posto |
| Controle de estoque | quantidade desejada, reserva, comparador |

## Arquitetura
- `storage.supply` (Java puro): `Need`, `SupplyPlanner`, `RouteSearch`.
- `storage.minecraft`: `Cargo` (pilha + destino) no lugar da pilha nas esteiras, `TransportGraph`, `DispatcherBlockEntity`, `SupplyPostBlockEntity`; `ArmBlockEntity` comum ao carregador e ao expedidor; `FacingBlock`.
- Custo limitado: até 1024 blocos por busca, mapa refeito a cada 3 s, e só durante as viagens do braço.

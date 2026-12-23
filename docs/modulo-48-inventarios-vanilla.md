# Módulo 48 — Integração com inventários vanilla

Tudo passa pela interface padrão do NeoForge (`Capabilities.ItemHandler`) e pelas regras do próprio jogo. **Nenhum bloco vanilla foi modificado**, e não há mixins.

## O que conversa com o quê
| Do jogo | Com o mod |
|---|---|
| Baú, baú duplo, barril | esteira entrega; carregador tira e põe; **entram no armazém** |
| Funil | abastece máquinas, esteiras, contêineres, caixas e central; tira os produtos; **embaixo de uma esteira, recolhe o que passa** |
| Dropper | entrega em qualquer bloco do mod virado para ele |
| Dispenser | itens lançados na esteira são recolhidos; **coloca contêineres, caixas e reservatórios** com o conteúdo, como faz com a caixa de shulker |
| Fornalha, suporte de poções, crafter | esteira e carregador respeitam o lado de cada um: por cima o ingrediente, de lado o combustível |
| Vagonete e barco com baú | esteira entrega e carregador tira ou põe, quando param no lugar |
| Comparador | lê máquinas, esteiras, contêineres, caixas, reservatórios e a central, na mesma escala de um baú |
| Caixa de shulker | entra no armazém; cheia, não entra em contêiner nem caixa |

Blocos de outros mods com inventário padrão funcionam do mesmo jeito.

## Baús no armazém
Baús, barris e caixas de shulker encostados na central (ou em blocos ligados a ela) fazem parte do armazém. Um baú duplo conta uma vez.

**Organizar também mexe nos baús ligados.** Para deixar um de fora, não o encoste no armazém. A lista fica na tag de bloco `mechanica:warehouse_storage`, que um datapack pode mudar. O baú do End nunca entra, porque o conteúdo é de cada jogador.

## Arquitetura
- `InventoryAccess`: acha o inventário de um lugar, primeiro no bloco e depois em vagonetes e barcos. Usado por esteiras e carregadores.
- `CombinedInventory`: o inventário do armazém saiu da central para uma classe própria, que só conhece a interface padrão.
- `BlockCluster.withoutSecondHalves`: baú duplo sem contar em dobro.
- `ComparatorScale`: a conta do comparador, num lugar só.

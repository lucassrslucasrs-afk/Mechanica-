# Módulo 46 — Transporte de itens

Seis blocos que levam itens entre inventários do jogo, de máquinas e de outros mods. Todos têm limite de velocidade, e todos menos a calha precisam de um eixo girando.

| Bloco | O que faz |
|---|---|
| Esteira | leva os itens para onde aponta; na ponta, entrega no inventário ou no próximo transportador |
| Elevador de itens | sobe; empilhe quantos quiser. No topo, entrega na frente |
| Calha | desce por gravidade, a 2 m/s, sem eixo |
| Classificador | o que está no filtro segue em frente; o resto sai pelos lados. Filtro vazio: tudo sai pelos lados |
| Distribuidor | reveza entre a frente e os dois lados, pulando quem está cheio |
| Carregador | tira do inventário de trás e entrega na frente; redstone pausa |

## Uso
| Ação | Resultado |
|---|---|
| Colocar | aponta para onde você olha; o carregador fica preso ao baú clicado. Agache para colocar em cima de outro bloco do mod |
| Clicar com um item | põe até 4 na esteira; no classificador, põe ou tira do filtro (9 itens, não gasta) |
| Mão vazia | recolhe os itens de cima; sem itens, mostra rotação e filtro |
| Agachado, mão vazia | gira |

A esteira também recebe de funis e recolhe itens jogados em cima, quando está girando.

## Movimento e custo
- Esteiras, classificadores, distribuidores e elevadores encostados **passam a rotação uns aos outros**. Basta encostar um eixo num deles.
- Velocidade: rotação × raio do rolete (0,1 m), até 4 m/s. Com 150 RPM, 1,6 m/s.
- Pacotes de até 4 itens, 4 por bloco. Cada item pesa 2 kg.
- Na esteira, o eixo vence o atrito. No elevador, gasta exatamente massa × gravidade × altura.
- Sem destino ou com destino cheio, os itens esperam. Nunca caem nem somem.

## Exemplo
Baú → carregador → esteira → classificador → máquina, com um motor e uma embreagem no eixo da esteira.

## Arquitetura
- `storage.transport` (Java puro): `Belt` (fila de pacotes num bloco), `TransportKind` (entradas e saídas de cada tipo), `TransportPhysics` (velocidade e peso).
- `storage.minecraft`: `TransportBlock(Entity)` para os cinco transportadores, `LoaderBlock(Entity)`, `ItemHandoff` (entrega ao vizinho), `BeltInput` (vista para funis).
- `client.storage.TransportRenderer` desenha os itens. O cliente move os pacotes sozinho; o servidor só avisa quando algo entra, sai ou a velocidade muda, no máximo 5 vezes por segundo por bloco.
- Um pacote anda uma vez por tick, qualquer que seja a ordem em que o jogo atualiza os blocos.

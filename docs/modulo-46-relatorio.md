# Relatório — Módulo 46 (Transporte de itens)

Primeiro módulo da Etapa 10.

## Entregue
Seis blocos com receitas, modelos, texturas, loot e traduções, e o desenho dos itens em movimento.

| Item do plano | Bloco |
|---|---|
| Esteiras | Esteira |
| Transportadores | Esteira e Calha |
| Elevadores | Elevador de itens |
| Sistemas de transferência | Carregador |
| Separadores | Classificador (o nome Separador já é da máquina do Módulo 37) |
| Distribuidores | Distribuidor |

## Verificado (executado)
- 572 testes com shim mínimo de JUnit e substituto da JOML: 572/572 (7 novos): em linhas de 12 blocos com ordem de atualização sorteada, nenhum item some, se repete ou troca de lugar; tempo de percurso independente da ordem; fila com saída bloqueada; rodízio justo do distribuidor; energia do elevador igual a massa × g × altura na rede de eixos.
- Todo item tem como ser obtido, todo texto tem tradução, todo modelo tem textura.
- Tipos do lado Minecraft contra stubs escritos à mão. Isso NÃO prova que a API real é igual.

## NÃO verificado
- Build e execução com o NeoForge real. Registros e codecs não foram compilados nem com stubs.
- Em jogo: entrega em baús e máquinas, funis, itens desenhados em cima da esteira, aparência dos blocos, desempenho com muitas esteiras.

## Limitações
- Não há esteira inclinada: use o elevador ou a calha.
- Não carrega jogadores nem criaturas.
- A textura da esteira não se move; só os itens.
- O filtro compara o tipo do item, sem olhar encantamento ou desgaste.
- Cada esteira conta como um nó da rede de eixos (limite de 4096 por mundo, ajustável na configuração).

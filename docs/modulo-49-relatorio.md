# Relatório — Módulo 49 (Distribuição e logística automatizada)

## Entregue
Expedidor e Posto de abastecimento, com receitas, modelos, texturas, loot e traduções. Classificador e distribuidor passaram a seguir a rota de pacotes com destino.

## Verificado (executado)
- 586 testes com shim mínimo de JUnit e substituto da JOML: 586/586 (5 novos): ordem dos pedidos, reserva, rotas com sentido e com laço, bifurcação pelo caminho mais curto. Um deles simula 20 mil ticks de uma linha com dois postos consumindo: o estoque nunca passa do pedido, os dois são atendidos, a origem guarda a reserva e a conta dos itens fecha.
- Todo item tem como ser obtido, todo texto tem tradução, todo modelo tem textura.
- Tipos do lado Minecraft contra stubs escritos à mão. Isso NÃO prova que a API real é igual.

## NÃO verificado
- Build e execução com o NeoForge real. Registros e codecs não foram compilados nem com stubs.
- Em jogo: a rede de esteiras inteira com expedidor e postos.

## Limitações
- Um posto atendido por **dois** expedidores pode receber um pouco a mais, porque cada um só vê as esteiras que alcança.
- Se um posto for retirado com pacotes a caminho, eles seguem a regra normal dos blocos e podem parar no fim do ramo. Recolha com a mão vazia.
- Mudar as esteiras leva até 5 s para valer nas rotas.
- O pedido compara o tipo do item, sem olhar encantamento ou desgaste.
- Pedidos são definidos por cliques; não há tela.

# Eletricidade e calor

A rede comum trabalha a 120 V; os aparelhos funcionam de 80 a 160 V. Clique em qualquer bloco para ver tensão, corrente e potência.

## Eletricidade
- **Gerador:** o eixo entra por trás; os outros lados são contatos. Quanto mais corrente sai, mais pesado o eixo fica.
- **Cabo:** liga-se sozinho nos seis lados: liso entre cabos, com caixa de cobre nas curvas e um plugue de latão em cada aparelho. Quando há corrente, pulsos correm por ele no sentido da energia: quanto mais corrente, mais rápidos e claros; vermelhos, acima do limite. Ao ligar, uma garra corre até a ponta e aperta; ao soltar, o braço se recolhe. Aguenta 150 A; a 200 A derrete em cerca de dez segundos e cai no chão. Cabo comprido perde tensão.
- **Motor elétrico:** até 17 kW, eixo atrás. Clique agachado liga e desliga; redstone desliga.
- **Bateria** (básica, avançada, industrial): guarda o que sobra e entrega quando falta. As quatro barras de cada lado mostram a carga, e um comparador também a mede. A luz é verde carregando, laranja entregando e vermelha quando ela parou (gasta, fria ou quente demais). Carrega e entrega só por um cabo preso nos terminais de cobre; encostar um aparelho nela não liga nada. É colocada como um pistão, com os terminais apontando para você, em seis direções. Quebrada, leva a carga e o desgaste no item, que mostra uma barra e a dica com o quanto resta.
- **Disjuntor** (120 A): desliga com corrente demais. Clique liga e desliga; redstone desliga.
- **Caixa de fusível** (60 A): queima e corta. Um fio de cobre conserta.
- **Transformador:** eleva 120 V para 480 V, ou reduz de volta; clique agachado troca. Até 30 kW. Desliga com rede fraca e volta sozinho; se passar da carga, clique para religar. Na alta tensão a mesma potência usa um quarto da corrente: é o jeito de ir longe com cabo fino.
- **Lâmpada:** 100 W; o brilho segue a tensão.

## Calor
- **Aquecedor elétrico:** até 30 kW, em 120 ou 480 V. Esquenta caldeira, fundição e forno de tratamento, encostado ou por condutor, sem combustível. Clique agachado liga e desliga; redstone desliga.
- **Condutor de calor:** leva calor do quente para o frio. Encostado numa bateria, ajuda a resfriá-la.

A 120 V, um aquecedor inteiro pede 250 A: ponha um transformador perto dele, ou ele derrete o cabo. Um motor a carvão pequeno só lhe dá uns 12 kW: menos calor, mas funciona.

No código: `WireGrid` junta cabos em fila e resolve a rede (`ElectricalNetwork`); `HeatGrid` leva o calor; `LevelWires` e `LevelHeat` os ligam ao mundo.

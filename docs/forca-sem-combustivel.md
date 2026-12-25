# Força sem combustível

O gerador aceita qualquer rotação: manivela, roda de água, motor, turbina ou motor elétrico, por eixo, engrenagem ou correia. Clique nele para ver a força no eixo, a potência que ele toma e quanto rende.

## Manivela
Segure o clique com a mão vazia; agachado, gira ao contrário. Dá 600 W, a cerca de 260 RPM; com um gerador, leva uns 5 segundos para pegar rotação. Move um gerador com uma ou duas lâmpadas, ou uma máquina leve, como o separador. Cansa um pouco: gasta fome. Solta, para em cerca de 2 segundos. Vai presa em qualquer lado de um bloco, com o eixo por trás.

## Roda de água
| | Pequena | Grande |
|---|---|---|
| Altura | 3 blocos | 5 blocos |
| Potência máxima | 3 kW | 9 kW |
| Sem carga | ~290 RPM | ~290 RPM |

- **Queda de água** de um bloco de largura na borda: força total. No meio, em cima do cubo, não empurra.
- **Riacho** por baixo ou por cima: metade da força.
- **Traga a água por um canal** de um bloco que acabe em cima da borda da roda. Uma fonte solta no ar se espalha e empurra dos dois lados, que se anulam; o bloco avisa.
- Água parada não gira nada.
- Todo o espaço da roda precisa estar livre; um bloco no caminho a trava. Clique no cubo para saber o que falta.
- O eixo sai pelos dois lados. Várias rodas no mesmo eixo somam força, se girarem para o mesmo lado.

Aproximação de jogo: uma roda de verdade dá umas dez voltas por minuto. Aqui o cubo tem uma caixa de engrenagens, para ligar direto nas máquinas.

Água corrente não arranca mais eixos, engrenagens, cabos e lâmpadas.

No código: `industrial/water/WheelSize` faz a conta sem Minecraft; `WaterWheelBlockEntity` olha a água duas vezes por segundo.

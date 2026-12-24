# Veículos

Construa com blocos, clique no **painel de comando** e pilote. A frente do veículo é para onde o assento olha.

## Peças
- **Painel de comando:** clique com a mão vazia para montar e sentar. Precisa de um assento a até 2 blocos. Guarda hidrogênio.
- **Assento:** olha para onde você olha ao colocá-lo. Assentos a mais levam passageiros.
- **Armação de veículo:** bloco leve (25 kg) para o corpo. Tábuas e metais também servem, mas pesam mais.
- **Motor de veículo:** 300 kW. Clique com carvão para abastecer; cabem 256 carvões. O eixo sai pelas duas pontas.
- **Hélice:** clique agachado troca o tamanho: 3, 5 ou 9 blocos. Na frente ou atrás, puxa o veículo; para cima, é rotor.
- **Asa:** clique agachado a põe em pé, como cauda. **Superfície de controle:** igual, com a parte vermelha móvel; o lugar dela decide a função.
- **Roda:** o eixo entra pelo lado de dentro. Clique no fim de um eixo, ou na lateral do carro, para colocá-la.
- **Barra de direção:** leva os comandos do painel até as rodas e as superfícies de controle. Liga-se sozinha ao que encosta.
- **Envelope de balão:** feche uma caixa oca com ele. **Cilindro de hidrogênio** (5 kg): use no painel; só entra o que equilibra o peso.

## Ligar as peças
Nada funciona só por estar perto. A força e a direção seguem as peças.

- **Força:** da ponta do motor até o lado de dentro da roda, por eixos, engrenagens, junta cardan, inversor ou polias. Encostar a roda direto na ponta do motor também vale. Roda sem ligação gira solta.
- **Direção:** barras do painel até a roda, por qualquer lado, menos o de fora. As da frente viram para onde você aponta; as de trás, se ligadas, viram ao contrário, e a curva fica mais fechada.
- **Engrenagens:** pequena no motor e grande na roda dá o dobro da força e metade da velocidade. Ao contrário, corre mais e puxa menos.

| Do motor para a roda | Força | Velocidade máxima |
|---|---|---|
| direto, ou engrenagens iguais | normal | 108 km/h |
| pequena → grande | 2× | 54 km/h |
| grande → pequena | metade | 216 km/h |

As rodas ligadas ao mesmo motor precisam girar iguais e para o mesmo lado, senão a transmissão **trava**. Ao montar, o jogo avisa se falta ligar o motor, a direção, ou se travou. Os eixos encaixados vão com o veículo mesmo sem cola.

### Asas móveis e leme
- **Superfície de controle** só se mexe se uma barra de direção a ligar ao painel. Solta, fica parada como uma asa comum, e o jogo avisa.
- Superfícies encostadas uma na outra, na mesma posição, são uma peça só: basta a barra tocar em uma.
- No avião, use barras no lugar da armação do meio: uma linha do painel até a cauda e um braço para cada ponta de asa. Elas também seguram a fuselagem, pesam menos e quase não pegam vento.
- As rodas de um avião seguem a mesma regra. A da cauda, ligada, ajuda a virar na pista.

### Hélices
- O eixo entra pelo cubo e sai do outro lado: dá para pôr uma hélice depois da outra na mesma linha.
- O jeito mais simples é a ponta do motor encostada na hélice, como num avião.
- **Rotor:** motor deitado, junta cardan virada para cima, um eixo em pé e o rotor na ponta.
- **Várias hélices com um motor:** eixos e juntas levam a força, e engrenagens fazem os desvios.
- Hélice sem ligação não gira, e o jogo avisa. Cada grupo de motores só alimenta as hélices ligadas a ele.
- O cubo já tem redução: a relação das engrenagens não muda o empuxo. Cada encaixe perde um pouco de força.

Vai junto tudo que encosta em peça de veículo, menos o que está abaixo da peça mais baixa. Deixe espaço dos lados: uma parede encostada iria junto.

A [cola forte](nucleo-de-fisica.md) também prende blocos ao veículo.

## Teclas
| | Frente / trás | Lados | Pular / correr |
|---|---|---|---|
| Carro | acelera / ré | volante | freio (pular) |
| Helicóptero | anda | vira | sobe / desce |
| Avião | abaixa / levanta o nariz | inclina | mais / menos aceleração |
| Dirigível | anda / ré | vira | sobe / desce |

`R` liga o motor. `G`, parado, desmonta onde o veículo está; tombado, `G` o desvira primeiro. Agachar levanta.

## Receitas que funcionam
- **Carro:** rodas de trás com o motor atravessado entre elas, uma ponta para cada roda; barra de direção entre as da frente, subindo até o painel; armação e assento.
- **Helicóptero:** motor, junta cardan para cima, um eixo e dois rotores de 9 blocos, em cima do meio do peso. Se o peso estiver longe do rotor, o jogo avisa ao montar.
- **Avião:** motor no nariz com a hélice de 5 blocos encostada na ponta, asa de 5 blocos para cada lado, superfícies nas pontas e na cauda, uma em pé atrás, todas ligadas ao painel por barras, 2 rodas sob a asa e 1 na cauda. Acelere na pista por uns 6 segundos e segure para trás. Se a asa estiver na frente demais, o jogo avisa ao montar.
- **Dirigível:** caixa de 9 × 9 × 16, 11 cilindros, uma hélice para cima e uma de cada lado, ligadas ao mesmo motor por juntas e engrenagens.

No código: `VehicleBuilder` transforma blocos em `VehicleParts`; `VehicleStores` cuida do carvão e do gás; `VehicleAssembly` monta e desmonta. `DriveTrace` segue eixos e engrenagens; `DriveBuilder` acha as rodas e hélices de cada motor e o que o painel comanda.

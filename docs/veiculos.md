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
- **Barra de direção:** leva o volante do painel até as rodas. Liga-se sozinha ao que encosta.
- **Envelope de balão:** feche uma caixa oca com ele. **Cilindro de hidrogênio** (5 kg): use no painel; só entra o que equilibra o peso.

## Ligar o carro
Nada funciona só por estar perto. A força e a direção seguem as peças.

- **Força:** da ponta do motor até o lado de dentro da roda, por eixos, engrenagens, junta cardan, inversor ou polias. Encostar a roda direto na ponta do motor também vale. Roda sem ligação gira solta.
- **Direção:** barras do painel até a roda, por qualquer lado, menos o de fora. As da frente viram para onde você aponta; as de trás, se ligadas, viram ao contrário, e a curva fica mais fechada.
- **Engrenagens:** pequena no motor e grande na roda dá o dobro da força e metade da velocidade. Ao contrário, corre mais e puxa menos.

| Do motor para a roda | Força | Velocidade máxima |
|---|---|---|
| direto, ou engrenagens iguais | normal | 108 km/h |
| pequena → grande | 2× | 54 km/h |
| grande → pequena | metade | 216 km/h |

As rodas ligadas ao mesmo motor precisam girar iguais e para o mesmo lado, senão a transmissão **trava**. Ao montar, o jogo avisa se falta ligar o motor, a direção, ou se travou. Os eixos encaixados vão com o carro mesmo sem cola.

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
- **Helicóptero:** 1 ou 2 motores e um rotor de 9 blocos em cima do centro.
- **Avião:** hélice de 5 blocos na frente, asa de 5 blocos para cada lado, superfícies nas pontas e na cauda, uma em pé atrás, 2 rodas sob a asa e 1 na cauda. Acelere na pista por uns 6 segundos e segure para trás. Se a asa estiver na frente demais, o jogo avisa ao montar.
- **Dirigível:** caixa de 9 × 9 × 16, 11 cilindros, uma hélice para cima e uma de cada lado.

No código: `VehicleBuilder` transforma blocos em `VehicleParts`; `VehicleStores` cuida do carvão e do gás; `VehicleAssembly` monta e desmonta. `DriveTrace` segue eixos e engrenagens; `DriveBuilder` acha as rodas de cada motor e as ligadas ao volante.

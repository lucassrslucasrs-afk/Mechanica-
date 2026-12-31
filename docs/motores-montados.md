# Motores montados (motores industriais, módulo 1)

Um motor a combustão montado bloco a bloco. O controlador lê a estrutura a cada segundo e diz o que reconheceu ou o que falta.

## Peças

| Bloco | Regra |
|---|---|
| Controlador | Na ponta do virabrequim, na linha dele. O eixo sai pelo lado oposto. Recebe os galões. |
| Virabrequim | Fila reta. Cada bloco leva até 2 cilindros e aguenta 200 N·m. |
| Cilindro | Ao lado do virabrequim, com um cabeçote na ponta. |
| Cabeçote com vela | Gasolina: 16 kW por cilindro, 3000 RPM, rendimento 28%. |
| Cabeçote com injetor | Diesel: 20 kW por cilindro, 1800 RPM, rendimento 36%. |
| Admissão e escape | 1 de cada a cada 4 cilindros, tocando os cabeçotes. |
| Arrefecedor | Tira calor; sem o bastante, passa de 120 °C a plena carga. |
| Tanque | Pelo menos 1. |
| Partida | Tocando o virabrequim. |
| Base | Corta 10% da vibração cada, até a metade. |

Biocombustível serve nos dois cabeçotes, com 85% da força. Não dá para misturar os dois tipos de cabeçote.

## Formatos

Todos os cilindros para cima: em linha. Para baixo: invertido. Deitados: horizontal. Dois lados em ângulo reto: em V. Lados opostos: contraposto. Três lados ou mais: radial.

## Contas

- Potência = menor entre (cilindros × kW por cilindro) e (blocos de virabrequim × 200 N·m × giro).
- O giro do virabrequim desce para o giro do eixo do mundo (~30 rad/s) por uma redução interna.
- Classe pela potência e pelos cilindros: M1 (até 4 cil.), M2 (60 kW ou 5–8), M3 (200 kW ou 9–16), M4 (600 kW ou 17–32), M5 (1,5 MW ou mais).
- Consumo = potência ÷ (rendimento × poder calorífico).

## O que ainda não tem

- Animação de pistões e virabrequim.
- Tela própria do controlador (vem no módulo 5).
- A estrutura é relida a cada segundo, não na hora em que um bloco muda.
- Gasolina e diesel saem direto do misturador, sem refinaria.

# Motor elétrico montado (módulo 2)

| Bloco | Regra |
|---|---|
| Controlador | Na ponta do rotor, na linha dele. O eixo sai pelo lado oposto. Cabos em qualquer lado. |
| Rotor | Fila reta. Cada bloco aguenta 120 N·m (22,6 kW a 1800 RPM). |
| Estator | Do lado do rotor, até 4 por bloco. |
| Bobinado | Tocando um estator, até 2 por estator. 6 kW cada. |
| Carcaça magnética | 1 a cada 4 estatores, tocando estator ou bobinado. |
| Mancal | Pelo menos 1 tocando o rotor. |
| Partida suave | Obrigatória acima de 30 kW. Rampa de 3 s (sem ela, 1 s). |
| Inversor | Opcional: giro de 25% a 100% por painel ou controlador programável; +3% de rendimento. |
| Excitatriz | Opcional, tocando o rotor: motor síncrono. |
| Ventilador | Opcional: tira 500 W/K. |
| Saída extra | Na outra ponta do rotor, na linha. Até 2. |

## Contas

- Potência = menor entre (bobinados × 6 kW) e (blocos de rotor × 120 N·m × 188,5 rad/s). Com inversor, potência × giro escolhido (torque constante).
- Rendimento: indução 85%, síncrono 91%, +3% com inversor. Pedido à rede = potência ÷ rendimento.
- Cada cabo deixa passar 135 A: uns 16 kW na rede comum de 120 V, 4 vezes isso na alta tensão.
- A força se divide igual entre o controlador e as saídas extras.
- Calor: perda = pedido × (1 − rendimento). Acima de 155 °C desarma até cair 40 °C.
- Sobrecarga (indução): eixo abaixo de 70% do giro, com o motor dando tudo, por 8 s → desarma 10 s.
- Perda de sincronismo (síncrono): abaixo de 85% do giro por 1 s → desarma 10 s.

## O que ainda não tem (módulo 2)

- Divisão de força ajustável entre as saídas (é sempre igual).
- Tela própria do controlador (módulo 5).
- Animação do rotor girando dentro do motor.

# Turbinas e máquina a vapor montadas (módulo 3)

Um controlador só, na ponta do rotor. A alimentação e o que gira o rotor decidem o tipo:

| Alimentação | Pás | Pistões |
|---|---|---|
| Câmara de vapor | Turbina a vapor (rotor a 3000 RPM) | Máquina a vapor (300 RPM) |
| Tomada d'água | Turbina hidráulica (500 RPM) | não serve |
| Câmara de combustão | Turbina a gás (6000 RPM) | não serve |

Todas têm redutor embutido: o eixo do mundo gira a 240 RPM no melhor ponto, o regulador fecha entre 260 e 300 RPM e a máquina desarma acima de 420 RPM.

## Regras

- Rotor em fila reta; pás do lado (até 4 por bloco) ou pistões (até 2 por bloco), nunca os dois.
- Carcaça: 1 a cada 4 pás. Distribuidor: 1 a cada 4 pistões.
- Vapor precisa de regulador de pressão.
- Só uma alimentação por máquina.
- Estágios = blocos de rotor com pás ou pistões.

## Contas

- Vapor: 0,05 kg/s por conjunto de pás, 0,035 kg/s por pistão. Usa a física de vapor que já existia (caldeira a 25 bar, escape no ar ou no condensador). Várias caldeiras dividem os bocais.
- Rendimento: turbina a vapor 62% + 6% por estágio extra (até 88%); pistões 55% + 10% por câmara de expansão (até 2); hidráulica 75% + 4% por estágio (até 92%); gás 26% + 3% por estágio (até 40%).
- Hidráulica: potência = 1000 × 9,81 × altura da coluna (até 32) × 0,05 m³/s por pás × rendimento.
- Gás: 12 kW por conjunto de pás; queima galões a potência ÷ (rendimento × poder calorífico). 12% do calor vai para a carcaça: cada carcaça tira 3 kW, cada refrigeração 15 kW; sem o bastante, a potência cai na mesma proporção.

## O que ainda não tem (módulo 3)

- A água da turbina hidráulica não é gasta nem precisa de saída: só conta a altura da coluna.
- Geradores auxiliares, controladores adicionais e alimentação elétrica do controlador (módulo 5).
- Animação das pás girando.

# Motor naval e núcleos energéticos (módulo 4)

## Motor naval

Um bloco de motor de veículo: 1500 kW, 1100 kg, tanque de 1024 carvões, rendimento 30%. O trocador de calor com a água do mar tira 400 kW de calor, então não precisa de radiador (simplificado: vale também fora da água). Liga na hélice de barco como os outros motores. Os outros componentes navais pedidos já existiam: hélice de barco, leme, eixos de transmissão, caixa de câmbio e cabine com painel.

## Núcleos energéticos

| Núcleo | Calor/entrada por bloco | Rendimento | Saída por bloco | Combustível |
|---|---|---|---|---|
| Hidrogênio | 36 kW | 55% | 19,8 kW | cilindro de hidrogênio, 60 MJ |
| Fluxo (experimental) | 100 kW | 80% | 80 kW | célula de fluxo, 200 MJ |
| Éter (fictício) | 300 kW | 35% | 105 kW | barra de éter, 3 GJ |

- Cada núcleo encosta numa câmara. Conversores: 1 a cada 100 kW de saída.
- Refrigeração avançada: 60 kW de calor cada. Sem o bastante, a potência cai na mesma proporção.
- Hidrogênio pede módulo de alimentação. Fluxo e éter pedem controle de segurança e estabilizadores (1 por núcleo de fluxo, 1 a cada 2 de éter).
- Instabilidade: sobe 4%/s por estabilizador que falta (no nível escolhido); em 100% desliga 30 s.
- Saída no eixo de trás do controlador (redutor e regulador das turbinas montadas) ou nos cabos com transmissor (fonte de 126 V).
- O núcleo de éter é inventado para o jogo: não imita nenhuma instalação nuclear real.

## O que ainda não tem (módulo 4)

- O motor naval é um bloco único, não uma estrutura montada.
- Animações e efeitos de luz pulsando nos núcleos.
- A tela própria do controlador (módulo 5).

# Painel industrial e manutenção (módulo 5)

Encoste o painel industrial em qualquer controlador montado e clique. A tela pede dados ao servidor a cada meio segundo; os comandos também passam pelo servidor, que confere distância e dono.

| Controle | Combustão | Elétrico | Turbina | Núcleo |
|---|---|---|---|---|
| Potência / carga | acelerador, se o motor tiver | limite do pedido à rede | limite da abertura | nível de potência |
| RPM | — | com inversor | — | — |
| Prioridade | — | sai primeiro se a tensão cair abaixo de 92% (prioridade 0 e 1) | — | — |
| Proteção automática | para com 95% de desgaste | para com 95% de desgaste | para com 95% de desgaste | para com 95% de desgaste ou 90% de instabilidade |
| Inicializar | liga | liga e limpa sobrecarga e perda de sincronismo | liga e limpa o disparo se o giro baixou | liga |
| Manutenção (1 barra de ferro) | conserta o desgaste da máquina | zera o desgaste | zera o desgaste | zera o desgaste |

## Desgaste

- Gastam as peças que mais trabalham: bobinados (elétrico), pás ou pistões (turbina), blocos de núcleo.
- A plena carga e frio, uma peça dura 20 horas ligada. Parado não gasta; carga baixa gasta 20%; calor perto do limite gasta até 4 vezes mais.
- Cada bloco gasta entre 80% e 120% do normal, para um quebrar antes.
- Média acima de 50%: até 20% de força a menos (no núcleo, o combustível que sobra vira calor).
- Uma peça em 100%: danificada, o motor para. Quebre aquele bloco e ponha outro (o painel diz onde), ou faça a manutenção.
- O motor a combustão usa o desgaste de máquina que já existia (geral, não por peça).

## O que não entrou no módulo 5

- Adaptador para o Create: não dá para fazer sem colocar o Create como dependência de compilação, e eu não consigo testá-lo aqui.
- Animações novas (pistões, pás, ventiladores) e luzes indicadoras nos controladores.
- Desgaste por peça no motor a combustão.

# Motores montados nos veículos

Monte o motor no chão, confira no controlador que ele foi reconhecido e monte o veículo em volta (eixo, câmbio, rodas ou hélice no lado de saída do eixo).

| Motor | No veículo |
|---|---|
| Combustão | potência e rendimento das peças; esquenta como os motores por peças (arrefecedores contam como resfriamento próprio, radiadores do veículo ajudam) |
| Elétrico | gasta das baterias do veículo, como os motores elétricos por peças |
| Turbina a vapor ou pistões | queima o combustível do veículo; caldeira e ciclo deixam chegar ao eixo uns 20% do rendimento da turbina |
| Turbina a gás | queima o combustível do veículo, com o rendimento da turbina |
| Núcleos | entregam a potência de saída; no veículo também gastam o combustível do veículo |
| Turbina hidráulica | não serve: andando não há queda d'água |

- O eixo sai pelo mesmo lado que no chão. Saídas extras do motor elétrico e o transmissor dos núcleos não contam no veículo.
- As peças pesam o que valem (um cilindro 140 kg, um rotor 150 kg...). O controlador pesa 80 kg.
- Precisa de tanque de combustível do veículo para os que queimam combustível, e de baterias para o elétrico.

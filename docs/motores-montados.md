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

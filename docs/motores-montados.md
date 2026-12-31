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

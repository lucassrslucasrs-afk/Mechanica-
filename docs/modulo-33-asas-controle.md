# Asas e superfícies de controle (Módulo 33)

Pacote `physics.aero`.

## Asas a partir de blocos (`WingBuilder`)
Blocos de asa (`WingBlock`: lado de cima, frente, perfil plano ou curvo) ligados no mesmo plano formam uma asa, dividida em até 6 faixas. O formato define tudo:
- **Envergadura**: alongamento = vão² / área. Asa comprida e estreita rende mais.
- **Largura de cada trecho**: área e ponto de aplicação (1/4 da corda). Asas em delta e afiladas funcionam sem regra especial.
- **Duas metades separadas só pela fuselagem** contam como uma asa inteira.
- As faixas dão amortecimento de rolagem e permitem que a ponta estole antes da raiz.

## Superfícies móveis (`ControlSurface`)
Parte traseira da corda que se move. Eficácia pela teoria do perfil fino, com perda de 20 %. O atuador tem velocidade e torque limitados: com vento forte, não alcança o curso todo.

## Comandos (`FlightControls`)
O papel sai da posição em relação ao centro de massa: profundor, aileron ou leme. Asas em delta e caudas em V recebem a mistura certa sem configuração.

`PilotInput` (−1 a 1): arfagem positiva levanta o nariz, rolagem positiva abaixa a asa direita, guinada positiva vira para a direita.

## Assistência (`StabilityAssist`)
Amortece giros e nivela quando o piloto solta o comando. Usa só as superfícies, então precisa de velocidade.

Limite medido no avião de teste, conforme o peso no nariz:
| Margem de estabilidade | Sem assistência | Com assistência |
|---|---|---|
| +0,20 m | inclina e mergulha aos poucos | voa nivelado |
| −0,21 m | perde o controle | voa nivelado |
| −0,34 m ou pior | capota | capota |

Ou seja, ela ajuda um avião um pouco desequilibrado, mas não substitui um bom projeto.

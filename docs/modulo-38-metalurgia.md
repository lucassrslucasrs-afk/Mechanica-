# Metalurgia e transformação térmica (Módulo 38)

## Blocos
| Bloco | Papel |
|---|---|
| **Fundição** | derrete metais e forma ligas. Vaza sozinha na mesa encostada na **frente** |
| **Mesa de moldagem** | recebe o metal num molde e deixa esfriar. O molde não se gasta |
| **Forno de tratamento** | aquece, segura a temperatura e resfria |

Água encostada (qualquer lado) esfria a mesa cerca de 4 vezes mais rápido e é obrigatória para temperar.

## Fazer aço
1. Fundição com a mesa na frente e um molde de lingote nela (clicar com o molde).
2. Pôr na fundição: carvão (combustível), **1 pó de carvão** e 8 ferros. Pôr o pó **antes** do ferro, senão o ferro pode vazar puro.
3. Acima de 1538 °C o ferro derrete, absorve o carbono e vira aço. Enquanto há liga se formando, nada vaza.
4. Pegar os lingotes na mesa com a mão vazia, ou com um funil embaixo.

Um lote de 8 ferros leva ~134 s e 6 carvões com a fundição fria; depois, ~80 s e 3 carvões. Manter quente economiza.

## Outros
| Resultado | Como |
|---|---|
| Liga vermelha | 1 cobre + 1 redstone. Conduz melhor que o cobre (fictícia) |
| Engrenagens | molde de engrenagem, 2 lingotes |
| Chapa de aço | molde de chapa. A prensa recusa aço: é duro demais |
| Aço temperado | forno de tratamento: 847 °C por 10 s e água |
| Recozer | aço temperado volta a ser aço comum: 677 °C e ar |

Reciclagem: chapas, engrenagens e blocos de ferro e cobre voltam ao cadinho.

## Modelo
- `MetalCharge`: cada metal derrete no próprio ponto de fusão; a temperatura para ali até o calor latente ser pago. Energia exata nos dois sentidos.
- `Foundry`: usa a fornalha do Módulo 23 com ar pré-aquecido pelos gases de saída. Só queima enquanto há metal para esquentar.
- `Alloy`: proporção em massa e temperatura mínima.
- Aqui um lingote pesa ~0,9 kg, como um de verdade (`MetalUnits`), e não 1/9 de um bloco de 1 m³.
- Ponto de fusão e calor latente são propriedades do material: `melting_point` e `latent_heat` no JSON.

## Datapack
`data/<ns>/mechanica/`: `charge` (quanto metal há num item), `alloy`, `casting` e `heat_treatment`.

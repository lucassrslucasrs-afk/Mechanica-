# Fabricação avançada (Módulo 39)

Cinco máquinas movidas por eixo (atrás), como as do Módulo 37.

| Máquina | Faz | Erro com máquina e ferramenta novas |
|---|---|---|
| **Serra** | tora → 6 tábuas; chapa de cobre → fio | 0,5 mm |
| **Torno** | eixos, hastes, anéis de rolamento | 0,05 mm |
| **Furadeira** | bicos, corpos de válvula | 0,1 mm |
| **Fresadora** | engrenagem de precisão, pá de turbina | 0,06 mm |
| **Montadora** | rolamento, válvula, bobina, estrutura de máquina | 0,05 mm |

## Escolher a peça
Um lingote pode virar várias peças. **Agachar e clicar com a mão vazia** passa para a próxima; depois da última, desliga. O material da peça anterior volta para o jogador.

## Ferramentas
Clicar com a ferramenta monta; com outra na mão, troca.

| Ferramenta | Dureza | Acabamento | Corta |
|---|---|---|---|
| Aço | 5,5 | pior (1,2×) | madeira, cobre, ferro |
| Aço temperado | 7 | normal | tudo isso e aço |
| Diamante | 10 | melhor (0,6×) | até aço temperado |

- A ferramenta precisa ser **1 ponto mais dura** que o material.
- Gasta conforme o volume cortado e a dureza: madeira quase não gasta.

## Precisão custa tempo
Cada peça tem um erro máximo (`tolerance_mm`). Se a máquina erra mais que isso a toda velocidade, ela avança mais devagar. Abaixo de 20 % da velocidade, recusa: "gasta demais para esta precisão". Máquina e ferramenta gastas erram mais; consertar ou trocar a ferramenta resolve.

## Energia
Corte: volume retirado × 4 × resistência do material (~2,6 J/mm³ em aço). Tempos: haste 16 s, anel de rolamento 57 s (34 s com diamante), pá de turbina 65 s.

## Datapack
`data/<ns>/mechanica/machining` e `cutting_tool`.

## Para que servem as peças
Rolamento, válvula, bobina, pá de turbina, bico, engrenagem de precisão e estrutura de máquina ainda não entram em nenhuma receita: são os componentes das máquinas grandes do Módulo 40.

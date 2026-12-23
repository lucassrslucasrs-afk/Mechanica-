# Processamento mecânico (Módulo 37)

Sete máquinas movidas por eixo. O eixo entra por trás; um motor a combustível pode ser ligado direto.

| Máquina | Como age | Aguenta | Exemplos |
|---|---|---|---|
| **Britador** | esmaga | pedra; metal não quebra | pedra → pedregulho → cascalho |
| **Triturador** | corta com lâminas | madeira, lã, metal; pedra cega as lâminas | tora → 8 serragens |
| **Moedor** | reduz a pó | pedra, carvão, minério bruto | cascalho → areia; ferro bruto → pó (+25 %) |
| **Prensa** | achata | metais dúcteis | lingote → chapa |
| **Misturador** | mexe | qualquer um | areia + cascalho + corante → concreto em pó |
| **Separador** | peneira | qualquer um | cascalho → sílex, pepita de ferro |
| **Compactador** | aperta | pós e farelos | 8 serragens → briquete |

## Material e máquina
Um processo **não traz energia nem tempo**. Eles são calculados:
- **Britar e moer**: lei de Bond, usada em mineração. Depende da dureza e do tamanho antes e depois.
- **Cortar e prensar**: resistência do material × volume × deformação.
- **Limite**: se a tensão ou a dureza passar da capacidade da máquina, ela recusa ("material duro demais").
- Material mais resistente também pesa mais no eixo.

`ProcessMath.ENERGY_SCALE` (1 %) é o único ajuste de ritmo. Tempos na potência nominal: cascalho 7 s, chapa de ferro 19 s, tora 27 s, areia 49 s.

## Uso
Clicar com o item abastece; com a mão vazia, pega os produtos e mostra o estado; agachado, liga e desliga; ferro conserta (a prensa só aceita conserto quando está quebrada, porque ferro também é material dela). Funis põem na entrada e tiram só da saída.

## Embreagem
A máquina só pesa no eixo quando há trabalho pronto. Por isso ela gira livre até pegar velocidade (mínimo de 40 % da nominal).

## Criar processos por datapack
`data/<ns>/mechanica/process/*.json`:
```json
{
  "machine": "crusher",
  "inputs": [{"item": "minecraft:cobblestone", "count": 1}],
  "outputs": [{"item": "minecraft:gravel", "count": 1, "chance": 1.0}],
  "material": "mechanica:stone",
  "volume": 1, "feed_mm": 300, "product_mm": 30
}
```
Sem material cadastrado, usar `"properties": {"density", "hardness", "tensile_mpa"}`. Prensa e compactador usam `strain`.

## Itens novos
Chapas de ferro e cobre, pós de ferro, cobre e carvão, serragem e briquete. Os pós de metal viram lingote na fornalha.

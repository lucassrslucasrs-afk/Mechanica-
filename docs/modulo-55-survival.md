# Módulo 55 — Integração com o Survival

**Regra:** a fábrica aproveita o que o mundo dá, mas não substitui o mundo.

## O que cada lugar abre
Calculado a partir das receitas reais.

| Fonte | O que depende dela |
|---|---|
| Superfície e mineração | energia, processamento, fundição, aço, corte, têmpera, usinagem, fluidos, armazenamento, precisão, produção em massa |
| Animais (couro) | esteiras: logística e abastecimento |
| Nether (quartzo) | sensores e módulos lógicos: automação, controle, abastecimento, central de armazém |
| Fortaleza do Nether (**varas de blaze**, novo) | queimador: motor grande e tudo o que vem depois dele |

O queimador trocou 4 chapas de aço por 2 varas de blaze. O custo ficou parecido, e agora o motor grande exige ir a uma fortaleza.

## O que nunca sai de uma máquina
Minério, carvão, redstone, diamante, esmeralda, couro, osso, pólvora, pérola do End, vara de blaze, netherita, fragmento de eco, ametista e outros prêmios de exploração. Um teste recusa qualquer receita que faça isso.

Ferro a partir de pedregulho é possível (britador + separador), mas um lingote custa 11 minutos de máquina e 3 carvões. Minerar sempre ganha.

## Baús do mundo
Peças do mod aparecem em baús do jogo. Nunca máquinas, e nunca o bastante para completar uma tecnologia.

| Lugar | Chance | O que pode vir |
|---|---|---|
| Ferreiros de vila | 60 % | chapa de ferro, eixo, pó de carvão |
| Mina abandonada | 40 % | eixo, engrenagem, pó de carvão, briquete |
| Naufrágio, ruína oceânica grande | 40 % | chapa e fio de cobre |
| Fortaleza (stronghold) | 50 % | aço, engrenagem de aço, ferramenta temperada |
| Fortaleza do Nether | 50 % | aço, válvula, bico |
| Bastião | 50 % | ferramenta temperada, engrenagem de aço, rolamento |
| Câmara do desafio | 30 % | bobina, fio de cobre, radiador |
| Cidade ancestral | 50 % | liga vermelha, módulo lógico, bobina |
| Cidade do End | 40 % | ferramenta de diamante, engrenagem de precisão, rolamento |

São arquivos de datapack: `loot_modifiers/` diz em quais baús, `loot_table/chests/` diz o quê. Só valem para baús ainda não abertos.

## Aldeões
| Profissão (nível) | Troca |
|---|---|
| Ferramenteiro (2) | compra 3 aços por 1 esmeralda |
| Ferramenteiro (3) | vende ferramenta temperada por 5 |
| Ferramenteiro (5) | vende ferramenta de diamante por 16 |
| Armoreiro (3) | compra 3 chapas de aço por 1 |
| Armeiro (3) | compra 2 aços temperados por 1 |
| Açougueiro (2) | compra 12 briquetes por 1 |
| Clérigo (3) | compra 4 ligas vermelhas por 1 |
| Cartógrafo (4) | compra 3 engrenagens de precisão por 2 |

Vender rende um pouco mais que vender ferro comum (4 por esmeralda). Comprar poupa trabalho, mas sai bem mais caro que fabricar. Não há compra e revenda com lucro.

O jogo sorteia as trocas de cada nível entre as dele e as do mod, então nem todo aldeão terá uma destas. Aldeões que já têm trocas definidas não mudam.

## Agricultura
| Entrada | Triturador |
|---|---|
| 16 folhas | 1 farinha de osso |
| 16 sementes de trigo | 1 farinha de osso |

Rende mais que a composteira (cerca de 23 para 1). Já existiam: açúcar de cana e farinha de osso com ganho no moedor.

## Construção e combate
O misturador faz pó de concreto em série e o compactador faz arenito e gelo. Ossos e varas de blaze rendem mais no moedor que na bancada, então caçar também paga.

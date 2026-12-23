# Módulo 53 — Receitas industriais

**Regra:** cada coisa é feita onde faz sentido. Quando a montadora existe, tudo o que leva peça montada (rolamento, válvula, estrutura de máquina, bobina) sai **dela**, não da bancada.

## Onde se faz cada coisa
| Lugar | O que faz |
|---|---|
| Bancada | as primeiras máquinas e o que é simples: 36 receitas |
| Fornalha | pó de minério em lingote |
| Prensa | chapas de ferro e de cobre |
| Fundição + moldes | lingotes, chapas e engrenagens; a chapa de aço só sai daqui, porque a prensa fria não deforma aço |
| Forno de tratamento | aço temperado |
| Serra, torno, furadeira, fresadora | fio, hastes, anéis, corpos de válvula, bicos, engrenagens de precisão, pás |
| **Montadora** | componentes, máquinas avançadas e melhorias: 23 receitas |

## O que foi para a montadora
| Tipo | Itens |
|---|---|
| Ferramentas | ferramenta de diamante, fresadora |
| Máquinas | controlador, variador, mesa de produção, central de armazém, reservatório, núcleo de processamento |
| Sistemas de energia | núcleo de motor, queimador, módulo de turbina |
| Melhorias (módulos) | carcaça, resfriamento, rolamentos, acionamento |

As receitas têm no máximo 4 materiais diferentes, que é o que a montadora aceita. O controlador passou a usar uma bobina no lugar do comparador.

## Produção em série
Esteira, sensor e módulo lógico continuam na bancada, mas a montadora gasta menos material:

| Item | Bancada | Montadora |
|---|---|---|
| 6 esteiras | 3 couros, 2 engrenagens, 1 eixo | 2 couros, 1 engrenagem, 1 eixo |
| 2 sensores | 2 chapas, 1 quartzo, 2 redstones, 1 fio | 1 chapa, 1 quartzo, 1 redstone, 1 fio |
| 2 módulos lógicos | 2 ligas vermelhas, 1 quartzo, 2 fios, 1 chapa | 1 liga vermelha, 1 quartzo, 2 fios, 1 chapa |

## Como descobrir uma receita no jogo
- **Na máquina:** agachar e clicar troca a peça, e agora mostra **o material que ela pede**.
- **Atalho:** clicar na máquina com a peça pronta na mão escolhe a operação que a faz.
- **Comando:** `/mechanica recipe` com um item na mão, ou `/mechanica recipe <item>`, mostra em que máquina ele é feito e para que serve. Qualquer jogador pode usar.

## Arquitetura
- Dados: `mechanica/machining/assembler/`. As receitas de bancada equivalentes foram apagadas.
- `RecipeText`, `RecipeCommand` e `MetallurgyBook.describe`.
- O comando `/mechanica` deixou de exigir operador; só `/mechanica structure` exige.

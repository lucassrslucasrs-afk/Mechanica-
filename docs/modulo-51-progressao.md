# Módulo 51 — Filosofia de progressão

## Princípios
1. **A receita não basta.** O que libera uma tecnologia são as peças, e as peças só saem das máquinas da tecnologia anterior. Conhecer uma receita avançada cedo não adianta.
2. **Toda dependência é física.** A furadeira precisa de aço porque é feita de aço. Nada fica travado por uma lista escondida.
3. **Dominar é produzir.** Uma tecnologia só conta como feita quando o jogador tem os itens que provam que ela funciona, quase sempre mais de um.
4. **Base vanilla.** Tudo começa com ferro, cobre, redstone e carvão. Quartzo e diamante levam ao Nether e às cavernas. Nenhum minério novo.
5. **Ramos, não corredor.** Depois do aço o jogador escolhe: corte e automação, ou tratamento térmico e usinagem.

## A árvore
| Nível | Tecnologia | Precisa de | Prova |
|---|---|---|---|
| 1 | Força mecânica | – | motor a combustível, prensa |
| 2 | Processamento | Força mecânica | chapa de ferro, moedor |
| 3 | Armazenamento | Processamento | contêiner |
| 3 | Fundição | Processamento | fundição, mesa de moldagem, engrenagem de ferro |
| 4 | Transporte | Fundição | esteira, carregador |
| 4 | **Aço** | Fundição | lingote e chapa de aço |
| 5 | Corte | Aço | serra, fio de cobre |
| 5 | Tratamento térmico | Aço | aço temperado |
| 6 | Automação | Corte | sensor, módulo lógico |
| 6 | **Usinagem** | Tratamento térmico | haste, rolamento, estrutura de máquina |
| 7 | Fluidos | Usinagem | reservatório |
| 7 | Armazém | Armazenamento, Usinagem | central de armazém |
| 7 | **Precisão** | Usinagem | engrenagem de precisão, pá de turbina |
| 7 | **Motores modulares** | Usinagem | núcleo de motor, queimador, carcaça |
| 7 | **Abastecimento** | Transporte, Automação | expedidor, posto |
| 7 | **Controle industrial** | Automação, Usinagem | controlador, variador |
| 8 | **Alto desempenho** | Motores modulares, Precisão | módulos de turbina e de acionamento |
| 8 | **Produção em massa** | Motores modulares, Precisão, Corte | núcleo de processamento |

### Acrescentadas na expansão dos veículos
| Nível | Tecnologia | Precisa de | Prova |
|---|---|---|---|
| 7 | Motores por peças | Usinagem | bloco de motor, virabrequim, alimentador |
| 7 | Tração elétrica | Corte, Usinagem | carcaça, estator, controlador |
| 7 | Navegação | Usinagem | casco e hélice de barco |
| 7 | Aviação | Corte, Usinagem | hélice, asa, superfície de controle |
| 8 | Submarinos | Navegação | tanque de lastro, escotilha |
| 8 | Jatos | Precisão | bloco e turbina de jato |
| 8 | Veículos pesados | Controle industrial | caixa de marchas pesada |
| 8 | Plasma | Tração elétrica | núcleo de plasma |
| 9 | **Propulsão avançada** | Jatos, Plasma | propulsor, reator, giroscópio |
| 7 | Chassis | Usinagem | chassi médio e chassi pesado |
| 7 | Pneus | Usinagem | pneu convencional e pneu off-road |
| 7 | Suspensão | Usinagem | mola reforçada e amortecedor convencional |
| 7 | Transmissão e freios | Usinagem | diferencial aberto e freio a disco |
| 7 | Esteiras | Usinagem | esteira metálica e diferencial para esteiras |
| 7 | Articulações | Usinagem | articulação de chassi e junta de braço |
| 7 | Hidráulica | Usinagem | bomba, reservatório e mangueira hidráulica |
| 7 | Oficina Mecânica | Usinagem | oficina mecânica |
| 7 | Acabamentos | Usinagem | capô, grade e para-choque |

*(Corrigida no Módulo 52: a usinagem depende do tratamento térmico, porque só uma ferramenta temperada corta aço.)*

## No jogo
- A árvore aparece na tela de **progressos** (tecla L), numa aba própria.
- Ao completar o que uma tecnologia pede, as receitas dela entram no livro de receitas. As primeiras aparecem com o primeiro lingote de ferro.
- Um progresso só conta se os anteriores estiverem completos, mesmo que alguém dê o item ao jogador.
- Para exigir também o conhecimento da receita, o servidor pode usar a regra do próprio jogo `/gamerule doLimitedCrafting true`. Ela vale para todas as receitas, inclusive as vanilla.

## Receitas que mudaram
Todas porque pulavam uma etapa:

| Item | Antes | Agora | Motivo |
|---|---|---|---|
| Molde de lingote | só tijolos | + chapa de ferro | não dependia do Processamento |
| Molde de engrenagem | tijolos e eixo | + chapa de ferro | igual |
| Serra | machado de ferro | chapa de aço | a serra só corta com ferramenta de aço |
| Forno de tratamento | chapas de ferro | chapas de aço | só serve para aço |
| Fresadora | chapa de cobre | rolamento | não dependia da Usinagem |
| Torno, furadeira, montadora | chapa de cobre | aço temperado | usinagem vem depois do tratamento térmico (Módulo 52) |
| Embreagem | chapa no centro | fio de cobre | é acionada por eletricidade |
| Variador | redstone | módulo lógico | tem 16 marchas controladas |
| Posto de abastecimento | chapas | esteiras | é ponto final de uma esteira |
| Módulos de acionamento e turbina, núcleo de processamento | chapas de aço | carcaças | não dependiam dos Motores modulares |

## Arquitetura
Só dados, sem código novo no mod:
- `advancement/<tecnologia>.json`: o progresso visível, com as provas.
- `advancement/unlock/<tecnologia>.json`: entrega as receitas quando as anteriores estão completas.

Um datapack pode mudar a árvore. `ProgressionTest` lê todos os arquivos de receita do projeto e prova que nenhuma tecnologia pode ser pulada.

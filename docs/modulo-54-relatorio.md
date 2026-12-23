# Relatório — Módulo 54 (Equilíbrio econômico)

## Entregue
| Item do plano | Onde |
|---|---|
| Custos de fabricação | preço de todos os itens, calculado das receitas |
| Tempo de produção, consumo, eficiência | mesmas fórmulas do jogo |
| Capacidade | custo por kW e por máquina equivalente |
| Disponibilidade de recursos | valores dos itens do jogo, declarados no documento |
| Benefícios da automação | tempo para se pagar, produção em série |

Quatro desequilíbrios corrigidos, todos nos dados: briquete, módulos grandes, serra e pó de cobre. Nenhuma classe do mod mudou.

## Verificado (executado)
- 610 testes com shim mínimo de JUnit e substituto da JOML: 610/610 (10 novos).
- Nenhum ciclo de receitas cria valor; derreter uma peça nunca devolve mais do que ela custou.
- Moer ferro com motor próprio se paga entre 20 min e 2 h; a máquina grande perde para a pequena no tamanho mínimo e ganha em escala.
- O carvão gasto por lingote na fundição e no forno foi medido na simulação, não estimado.
- Recursos conferidos: todo item tem como ser obtido.

## NÃO verificado
- Build e execução com o NeoForge real.
- Se o ritmo é **divertido**: isso só jogando.

## Limitações
- O valor dos itens do jogo é uma escolha; não considera sorte, vilarejos nem fazendas.
- O tempo que o jogador gasta montando e andando não entra na conta.
- Os tempos supõem potência nominal: motor sobrecarregado demora mais.
- Areia continua cara no moedor pequeno (49 s por bloco). Cavar é melhor; a máquina serve para quem não tem areia por perto.
- O britador custa mais que o moedor por causa do bloco de ferro. Foi mantido de propósito.

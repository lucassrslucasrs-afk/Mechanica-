# Relatório — Módulo 53 (Receitas industriais)

## Entregue
15 receitas levadas da bancada para a montadora, 3 receitas de produção em série, e três jeitos de consultar receitas dentro do jogo.

| Item do plano | Onde |
|---|---|
| Componentes, materiais | prensa, fundição, forno, usinagem (já existiam) |
| Máquinas, ferramentas, melhorias, energia, engenharia | montadora |
| Sistemas de fabricação apropriados | dez máquinas participam da fabricação |
| Não usar uma bancada genérica | teste proíbe peça montada na bancada |

## Verificado (executado)
- 600 testes com shim mínimo de JUnit e substituto da JOML: 600/600 (1 novo): nenhuma receita de bancada leva peça montada. Os testes que já existiam conferem as receitas novas: tempo entre 1 e 90 s, árvore sem atalhos nem exigências escondidas.
- **Os testes recusaram uma receita minha**: chapa de aço na prensa. O aço frio é duro demais para ela, então a receita foi retirada.
- Todo item tem como ser obtido, todo texto tem tradução.
- Tipos do lado Minecraft contra stubs escritos à mão. Isso NÃO prova que a API real é igual.

## NÃO verificado
- Build e execução com o NeoForge real.
- Em jogo: o comando, os textos da montadora, as receitas novas.

## Limitações
- Não há integração com mods de receitas (JEI, EMI).
- A montadora tem 23 opções: trocar uma a uma é demorado, use o atalho.
- No livro de receitas só aparece o que é da bancada e da fornalha.
- Quem já tem um mundo mantém os itens prontos; só o modo de fazer mudou.

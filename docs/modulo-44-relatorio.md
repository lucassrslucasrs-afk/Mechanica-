# Relatório — Módulo 44 (Controladores programáveis)

## Entregue
Bloco Controlador programável, com linguagem própria escrita em livro e pena, receita, modelo, texturas, loot e traduções.

| Item do plano | Onde |
|---|---|
| Entradas | redstone e 13 leituras por lado |
| Saídas | redstone e comando de atuadores |
| Condições, regras | `se ... entao ...`, `e`, `ou`, `nao`, comparações |
| Sequências, estados | `estado`, `ir`, `tempo` |
| Alarmes | `alarme`, com reconhecimento |
| Segurança | analisador fechado, limites fixos, saídas a zero em falha |

## Verificado (executado)
- 559 testes com shim mínimo de JUnit e substituto da JOML: 559/559 (12 novos): precedência, português e inglês, estados e tempos, alarmes, falta de sensor ou atuador, linha certa em cada erro, 60 mil textos aleatórios sem escapar do analisador, salvar e carregar a cada tick.
- Todos os exemplos da documentação são lidos pelo teste. O da partida de motor roda na rede de eixos, com e sem combustível.
- Todo item tem como ser obtido, todo texto tem tradução, todo modelo tem textura.
- Tipos do lado Minecraft contra stubs escritos à mão. Isso NÃO prova que a API real é igual.

## NÃO verificado
- Build e execução com o NeoForge real. Registros e codecs não foram compilados nem com stubs.
- Em jogo: leitura do livro, redstone saindo por cada lado, luzes.

## Limitações
- Só alcança os seis blocos encostados; não há rede entre controladores.
- Sem contas (somar, multiplicar) nem variáveis, de propósito.
- Livro assinado não é aceito, só livro e pena.
- Pressão, tensão, corrente e vazão ainda não têm bloco que as forneça.
- A configuração é por texto; telas ficam para o Módulo 45.

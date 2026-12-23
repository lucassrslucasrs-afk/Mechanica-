# Relatório — Módulo 37 (Processamento mecânico)

Feito a pedido do usuário antes da compilação com o NeoForge real.

## Entregue
Pacote `industrial.processing`; blocos das sete máquinas; 44 processos em JSON; 7 itens; receitas, modelos, texturas e traduções. `MachineBlock` e `MachineBlockEntity` reúnem o que o motor e as máquinas têm em comum.

## Verificado (executado)
- 496 testes com shim mínimo de JUnit e substituto da JOML: 496/496 (9 novos): quais materiais cada máquina aceita; energia pela lei de Bond; máquina ligada a um motor real da simulação, sem energia de graça; material duro pesa mais; eixo fraco; saída cheia; cada máquina 1 h em carga sem superaquecer; ingredientes em vários compartimentos.
- Os 44 arquivos de processo do mod: todos válidos, dentro da capacidade da máquina, com tempo entre 0,3 e 120 s e sem entradas repetidas.
- Tipos do lado Minecraft contra stubs escritos à mão. Isso NÃO prova que a API real é igual.

## Corrigido
- A máquina avisava "sem energia" quando o que faltava era material.
- Rotações nominais ajustadas à do motor: antes ~40 % da energia se perdia.

## NÃO verificado
- Build e execução com o NeoForge real, inclusive receitas, combustíveis (data map) e o visual.
- `ProcessCodecs` e os registros não foram compilados nem com stubs.

## Limitações
- Sem tela própria: tudo por clique e texto.
- Sem som nem animação.
- Separador dá sílex e pepitas de cascalho, que é renovável: rever no balanceamento (Módulo 54).
- As receitas não aparecem em JEI ou no livro de receitas; por enquanto, só na documentação.

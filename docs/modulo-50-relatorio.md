# Relatório — Módulo 50 (Gerenciamento de produção)

Último módulo da Etapa 10.

## Entregue
Mesa de produção com tela de três abas, receita, modelo, textura, loot e traduções. Todas as máquinas passaram a avisar o que gastam e fazem.

| Item do plano | Onde |
|---|---|
| Recursos disponíveis, consumidos | aba Recursos |
| Produtos fabricados | aba Recursos |
| Capacidade de produção | aba Máquinas, coluna Limite |
| Gargalos, máquinas paradas | aba Avisos |
| Necessidades de abastecimento | aba Avisos |

## Verificado (executado)
- 592 testes com shim mínimo de JUnit e substituto da JOML: 592/592 (6 novos): todo motivo de parada tem classificação; ritmo e totais; limite de itens; capacidade; diagnóstico acha o gargalo certo e não acusa linha parada de propósito.
- As telas foram desenhadas fora do jogo pelo próprio código, com uma fonte parecida. Isso corrigiu textos cortados.
- Todo item tem como ser obtido, todo texto tem tradução, todo modelo tem textura.
- Tipos do lado Minecraft contra stubs escritos à mão. Isso NÃO prova que a API real é igual.

## NÃO verificado
- Build e execução com o NeoForge real. Registros e codecs não foram compilados nem com stubs.
- Em jogo: abrir a tela, contagem das máquinas, desempenho com fábricas grandes.

## Limitações
- Só vê o que está carregado. O que as máquinas fizerem com a mesa descarregada não entra na conta.
- O limite é uma estimativa pelo ritmo recente, não pela receita.
- Duas centrais ligadas aos mesmos baús contam o estoque em dobro.
- Motores não têm "trabalhos por minuto".

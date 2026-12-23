# Relatório — Módulo 47 (Armazenamento industrial)

## Entregue
Contêiner, Caixa a granel, Reservatório e Central de armazém, com receitas, modelos, texturas, loot e traduções; três opções de configuração.

| Item do plano | Onde |
|---|---|
| Armazéns | Central de armazém |
| Contêineres, inventários industriais | Contêiner |
| Reservatórios | Reservatório |
| Organização de materiais | Caixa a granel; organizar da central |
| Capacidade configurável | seção `storage` da configuração |
| Preservar itens e dados | componente `mechanica:stored`; limites que nunca apagam |

## Verificado (executado)
- 578 testes com shim mínimo de JUnit e substituto da JOML: 578/578 (6 novos): um tipo por caixa, trava, capacidade reduzida sem perda; em 500 armazéns sorteados, organizar mantém a quantidade de cada item e nunca precisa de mais espaço; busca de blocos encostados; pressão; configuração.
- Texturas conferidas em imagem.
- Todo item tem como ser obtido, todo texto tem tradução, todo modelo tem textura.
- Tipos do lado Minecraft contra stubs escritos à mão. Isso NÃO prova que a API real é igual.

## NÃO verificado
- Build e execução com o NeoForge real. Registros e codecs não foram compilados nem com stubs.
- **Em jogo, o mais importante deste módulo: quebrar e recolocar um bloco cheio sem perder nada.** Depende do jogo copiar o conteúdo para o item. Testar primeiro com itens sem valor.
- Janela do contêiner, baldes, item desenhado na caixa.

## Limitações
- A central não tem janela com busca; mostra só o resumo.
- O contêiner tem tamanho fixo.
- O medidor do reservatório é azul para qualquer líquido.
- Ainda não há canos: o reservatório enche com balde ou com blocos de outros mods.

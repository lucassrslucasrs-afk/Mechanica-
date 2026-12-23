# Relatório — Módulo 38 (Metalurgia e transformação térmica)

Feito a pedido do usuário antes da compilação com o NeoForge real.

## Entregue
Pacote `industrial.metallurgy`; blocos `foundry`, `casting_table` e `heat_treater`; 9 itens; materiais aço, aço temperado e liga vermelha; 4 registries de datapack; receitas, modelos, texturas e traduções. Nenhum minério novo.

## Verificado (executado)
- 507 testes com shim mínimo de JUnit e substituto da JOML: 507/507 (11 novos): fusão com energia exata; metal frio congelando o banho; proporção da liga; derreter 8 ferros; aço antes de vazar; molde no ar e na água; têmpera esperando água.
- Os arquivos do mod: cada liga é formada na simulação, cada peça cabe no cadinho, cada tratamento chega à temperatura, e as quantidades de itens batem com as proporções.
- Todo item e bloco novo tem modelo, textura, tradução e drop; toda receita cita itens que existem.
- Tipos do lado Minecraft contra stubs escritos à mão. Isso NÃO prova que a API real é igual.

## NÃO verificado
- Build e execução com o NeoForge real.
- `MetallurgyCodecs`, `ProcessCodecs` e os registros não foram compilados nem com stubs.
- Pontos de fusão e calores latentes foram escritos de memória, como os demais valores do Módulo 07: conferir com uma fonte.

## Limitações
- Quebrar a fundição perde o metal que está no cadinho.
- Metal líquido não aparece no cadinho nem escorrendo.
- Encostar em metal quente não machuca.
- Aço temperado ainda não tem uso: entra nas ferramentas do Módulo 39.
- Bloco de ouro não cabe no cadinho (19 kg); usar lingotes.

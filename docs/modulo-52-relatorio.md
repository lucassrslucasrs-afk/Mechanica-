# Relatório — Módulo 52 (Recursos e materiais de fabricação)

## Entregue
Papéis para os 31 itens, dicas em português e inglês, um item novo (radiador), uso para a liga vermelha e tags comuns para outros mods.

## Corrigido
- **Erro do Módulo 51.** A árvore dizia que a usinagem vinha logo depois do aço, mas tornear aço exige ferramenta de aço temperado. O teste antigo procurava etapas puláveis, não exigências escondidas. A árvore foi corrigida, ganhou a tecnologia Produção em massa (agora são 18) e um teste novo confere também esse lado, receita por receita.
- Liga vermelha sem função.

## Verificado (executado)
- 599 testes com shim mínimo de JUnit e substituto da JOML: 599/599 (3 novos): papel e texto de cada item; nenhum inútil ou redundante; nenhuma dependência escondida na árvore.
- Todo item tem como ser obtido, todo texto tem tradução, todo modelo tem textura.
- Tipos do lado Minecraft contra stubs escritos à mão. Isso NÃO prova que a API real é igual.

## NÃO verificado
- Build e execução com o NeoForge real.
- Em jogo: as dicas, a textura do radiador e as tags com outros mods.

## Limitações
- Ouro, pedra, madeira e diamante têm propriedades físicas, mas são itens vanilla: não ganham dica.
- Não há peça elétrica de potência (motor, gerador), porque os blocos elétricos ainda não existem.

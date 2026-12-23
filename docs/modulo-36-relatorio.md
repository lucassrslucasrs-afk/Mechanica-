# Relatório — Módulo 36 (Sistema geral de máquinas)

Início da Etapa 08. Feito a pedido do usuário antes da aprovação das Etapas 06 e 07 no jogo.

## Entregue
Pacotes `industrial.machine`, `industrial.engine`, `mechanical.grid`, `industrial.minecraft`; blocos `shaft` e `fuel_engine` com itens, modelos, receitas, drops, tags e traduções. `MechanicalNetwork` ganhou `lastState` e `maxNodes`.

## Verificado (executado)
- 487 testes com shim mínimo de JUnit e substituto da JOML: 487/487 (13 novos): cada estado com seu motivo; energia exata por lote; superaquecimento sem piscar; desgaste; troca de material; motor + dois eixos + carga conservando energia até acabar o carvão; sobrecarga; 4 h a plena carga; ligação só entre pontas de frente; corte da linha.
- Tipos do lado Minecraft contra stubs escritos à mão. Isso NÃO prova que a API real é igual.
- Coerência dos JSON: modelos citados existem, traduções iguais nos dois idiomas.

## NÃO verificado
- Build e execução com o NeoForge real, inclusive o visual dos blocos e as receitas.
- `ModBlocks`, `ModItems`, `ModBlockEntities`, `ModMachineCategories`, `ModCreativeTabs` e `Mechanica` não foram compilados nem com stubs.

## Limitações
- O eixo não gira visualmente: falta a animação.
- Ainda não há máquina que use a rotação; vem no Módulo 37.
- Só linha reta: engrenagem e caixa de mudança ainda não têm bloco.
- Rotação recomeça do zero ao recarregar o chunk.
- Dentro de uma estrutura móvel, o motor não funciona.
- Texturas são do próprio Minecraft.

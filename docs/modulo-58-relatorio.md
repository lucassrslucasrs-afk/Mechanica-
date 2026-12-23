# Relatório — Módulo 58 (Otimização)

## Entregue
| Item do plano | Situação |
|---|---|
| CPU, quantidade de máquinas | verificações por evento, sem avisos repetidos |
| Memória | estado de eixo montado só quando pedido |
| Redes mecânicas | até 27 vezes mais rápidas |
| Estruturas móveis | voar longe do chão quase não custa; no chão, 30 % menos |
| Renderização | itens de esteira com distância configurável |
| Sincronização | envios espalhados entre os ticks |
| Redes elétricas e térmicas | não mexidas: nenhum bloco do jogo as usa ainda, então não custam nada |

## Verificado (executado)
- 638 testes com shim mínimo de JUnit e substituto da JOML: 638/638 (4 novos).
- Rede mecânica antiga contra nova: 6,1 milhões de estados em redes sem perdas, passo a passo, e 6,2 milhões de estados em regime em redes com perdas.
- Queda de um corpo num morro: trajetória idêntica, bit a bit, com e sem o atalho de ar.
- Energia: em regime, o que entra é o que sai.
- Tipos do lado Minecraft contra stubs escritos à mão. Isso NÃO prova que a API real é igual.

## NÃO verificado
- **Nada foi medido dentro do Minecraft.** Os tempos são só da parte de cálculo do mod.
- Memória e quadros por segundo reais.
- Build com o NeoForge real.

## Limitações
- Veículos grandes são desenhados bloco a bloco. Um com milhares de blocos à vista pode baixar os quadros por segundo; juntar tudo num modelo só exige testar no jogo.
- Muitos veículos grandes se arrastando no chão ao mesmo tempo ainda são o caso mais pesado.
- Três opções do cliente ainda não têm efeito: `temperatureUnit`, `detailedTooltips` e `hudOpacity`.

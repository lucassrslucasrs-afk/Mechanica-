# Módulo 50 — Gerenciamento de produção

A **Mesa de produção** acompanha as máquinas, os armazéns e os postos em volta dela. **Ela só observa**: não liga, não desliga e não cria nada, então nenhuma receita, material ou condição é ignorada.

Mão vazia abre a tela; agachado, mão vazia, muda o alcance (8, 16, 24 ou 32 blocos em cada direção).

## A tela
| Aba | Mostra |
|---|---|
| Avisos | gargalos, máquinas paradas, o que vai acabar e postos sem estoque, do mais grave ao menos |
| Recursos | de cada item: estoque no armazém, quanto se usa e se faz por minuto e quanto tempo dura. Apontar mostra os totais |
| Máquinas | de cada tipo: quantas trabalham agora, parte do tempo ocupada, trabalhos por minuto e o limite se nunca parassem |

A roda do mouse rola a lista. Vermelho pede ação.

## Como decide os avisos
Olha os últimos 2 minutos. Uma parada conta a partir de 20% do tempo.

| Aviso | Significa |
|---|---|
| requer atenção | quebrada, superaquecida, travada, sem peça ou com material que não aguenta |
| falta rotação | o eixo não dá conta |
| saída cheia | falta escoar os produtos |
| falta material | só para máquinas que trabalharam há pouco; uma linha parada de propósito não é problema |
| **Gargalo** | trabalha sem parar **enquanto outra espera**: é ela que limita a linha |
| acaba em X min | menos de 5 minutos no ritmo atual |
| Acabou / Faltam | pedidos dos postos do Módulo 49, sem ou com estoque no armazém |

## Detalhes
- Ritmos dos itens: média de 5 minutos. Começam a aparecer 10 segundos depois de colocar a mesa.
- O estoque vem das centrais de armazém no alcance. Sem nenhuma, a coluna mostra "-".
- Até 64 itens diferentes por mesa. Os totais ficam salvos; os ritmos recomeçam ao recarregar o mundo.

## Arquitetura
- `industrial.production` (Java puro): `Activity`, `ActivityMeter`, `ItemLedger`, `MachineGroup`, `Diagnosis`.
- `industrial.minecraft.ProductionBus`: as máquinas avisam o que gastam e fazem, sem saber quem escuta.
- `storage.minecraft`: `ProductionDeskBlock(Entity)`, `ProductionView`, `ProductionNetwork`.
- `client.automation`: `InstrumentScreen`, base comum do painel do Módulo 45 e desta tela.

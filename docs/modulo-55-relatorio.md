# Relatório — Módulo 55 (Integração com o Survival)

## Entregue
| Item do plano | Onde |
|---|---|
| Obtenção de recursos, mineração | teste: todo material do jogo usado pelo mod tem fonte conhecida no Survival |
| Exploração, estruturas vanilla | peças em 9 grupos de baús |
| Agricultura | folhas e sementes viram farinha de osso |
| Combate | varas de blaze no queimador |
| Comércio | 8 trocas com aldeões (`world.village`) |
| Construção | já existia: concreto, arenito |
| Progressão industrial | cada região do mundo abre uma parte da árvore |

## Verificado (executado)
- 618 testes com shim mínimo de JUnit e substituto da JOML: 618/618 (8 novos).
- Máquinas não produzem nenhum dos prêmios de exploração; baús e aldeões não completam nenhuma tecnologia; nenhuma troca dá lucro em ciclo.
- Os modificadores de baú estão listados e apontam para tabelas que existem.
- Formato dos modificadores conferido na documentação do NeoForge 1.21.1.
- Tipos do lado Minecraft contra stubs escritos à mão. Isso NÃO prova que a API real é igual.

## NÃO verificado
- **Nenhum mundo Survival foi jogado.** O plano pede validar num mundo real; aqui a validação é por cálculo.
- Build e execução com o NeoForge real; as trocas e os baús em jogo.
- Os nomes dos baús do jogo foram escritos de memória. Se um estiver errado, aquele baú só não recebe peças.

## Roteiro para testar jogando
1. `/loot give @s loot minecraft:chests/village/village_toolsmith` várias vezes: devem aparecer chapas, eixos ou pó de carvão.
2. Repetir com `minecraft:chests/end_city_treasure` e `minecraft:chests/trial_chambers/reward`.
3. Criar um ferramenteiro novo e subir o nível: as trocas do mod entram no sorteio.
4. Montar um queimador: deve pedir 2 varas de blaze.
5. Começar do zero e anotar quanto tempo leva até o primeiro motor.

## Limitações
- No modo Pacífico não há blazes, então o motor grande não pode ser feito.
- O End só dá prêmios; nada do mod exige ir até lá.
- As trocas ficam no código; os baús podem ser mudados por datapack.

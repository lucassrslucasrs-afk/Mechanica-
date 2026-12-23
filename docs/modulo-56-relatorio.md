# Relatório — Módulo 56 (Sincronização multiplayer)

## Entregue
| Item do plano | Situação |
|---|---|
| Máquinas, estados | revisado: já eram calculados só no servidor |
| Estruturas, entidades | revisado; novo teste com três jogadores |
| Interfaces | já pediam dados ao servidor; agora cada pedido confere a permissão |
| Controle de permissões | **novo**: `OPEN`, `TEAM`, `OWNER` |

## Verificado (executado)
- 624 testes com shim mínimo de JUnit e substituto da JOML: 624/624 (6 novos).
- Esteira: 50 simulações de 3000 ticks com um servidor e três jogadores com atrasos diferentes, um deles entrando no meio. Todos veem os mesmos itens na mesma ordem.
- Estrutura voando: com atrasos de rede diferentes, os três jogadores terminam com a mesma pose do servidor.
- Nenhuma classe comum importa classes do cliente, o que derrubaria um servidor dedicado.
- Tipos do lado Minecraft contra stubs escritos à mão. Isso NÃO prova que a API real é igual.

## NÃO verificado
- **Nenhum servidor real foi iniciado e nenhum jogador real se conectou.** A rede é simulada nos testes.
- Build e execução com o NeoForge real; permissões em jogo.

## Roteiro para testar com dois jogadores
1. Iniciar um servidor dedicado: deve subir sem erro.
2. Os dois abrem o mesmo painel; um liga a máquina, os dois devem ver.
3. Um põe itens na esteira; o outro vê os mesmos itens andando.
4. Com `machineAccess = "OWNER"`, o segundo tenta clicar, quebrar e explodir a máquina do primeiro.
5. Um pilota e o outro viaja de passageiro.

## Limitações
- A permissão vale para jogadores. Funis, carregadores e esteiras de outra pessoa ainda podem tirar itens de uma máquina vizinha; para isso é preciso um mod de proteção de terreno.
- Estruturas móveis não têm dono: qualquer um pode sentar no assento livre. Montá-las só é possível por comando de administrador.
- `TEAM` usa o nome do dono na hora em que colocou o bloco. Se ele trocar de nome, a equipe deixa de ter acesso até ele recolocar.
- Outros jogadores vistos sobre uma estrutura ainda podem tremer (já era assim no Módulo 30).

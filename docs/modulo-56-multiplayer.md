# Módulo 56 — Sincronização multiplayer

**Regra:** o servidor decide tudo. O cliente só pede e mostra.

## Quem manda em quê
| Sistema | Servidor | Cliente |
|---|---|---|
| Máquinas, redes de eixos, estoque | calcula e guarda | recebe só o que aparece no bloco |
| Esteiras | põe, tira e entrega os itens | move os pacotes entre um envio e outro |
| Caixa a granel | guarda | recebe só o tipo de item, para desenhar |
| Telas (painel, mesa de produção) | monta os dados a cada pedido | pede de meio em meio segundo e fecha se não houver resposta em 3 s |
| Estruturas móveis | física e pose | interpola as poses recebidas |
| Pilotagem | confere se quem manda é o piloto | envia só as teclas |

O cliente tem só 4 pacotes para mandar: ler painel, ler mesa de produção, sentar e teclas do piloto. Nenhum leva o estado de uma máquina. Um teste falha se alguém criar outro sem revisar.

Vários jogadores podem abrir a mesma tela: o servidor responde a cada um e não guarda quem está olhando.

## Permissões
Arquivo `mechanica-server.toml`, seção `multiplayer`:

| `machineAccess` | Quem usa e quebra a máquina |
|---|---|
| `OPEN` (padrão) | todos, como um baú |
| `TEAM` | o dono e a equipe dele (comando `/team`) |
| `OWNER` | só o dono |

- O dono é quem colocou o bloco.
- A regra vale para clicar, abrir tela ou contêiner, continuar com a tela aberta, quebrar e explodir.
- Administradores sempre podem.
- Blocos colocados antes desta versão, ou por um dispenser, não têm dono e são de todos. Quebrar e recolocar resolve.
- Quem é recusado lê "Esta máquina é de Fulano".
- Os clientes não recebem quem é o dono de cada bloco. Contêineres quebrados não guardam dono.
- A proteção do spawn e os mods de terreno continuam valendo, porque agem antes, no clique e na quebra comuns do jogo.

## Código
| Classe | Papel |
|---|---|
| `config.MachineAccess` | a regra, sem depender do jogo |
| `data.Owner` | dono salvo no bloco |
| `world.access.AccessControl` | aplica a regra |
| `storage.transport.BeltSync` | quando mandar a esteira |

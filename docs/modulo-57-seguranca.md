# Módulo 57 — Segurança e integridade dos dados

**Regra:** nada que vem do cliente, do disco ou de outro mod é aceito sem conferir. Na dúvida, guardar o original e parar.

## O que estava errado e foi corrigido
| Problema | Efeito | Agora |
|---|---|---|
| Leitura que falhava no meio deixava itens na memória **e** na cópia preservada | dava para tirar os itens e, ao recarregar o mundo, eles voltavam: **duplicação** | o que foi lido pela metade é descartado; só a cópia vale |
| Quebrar um bloco com dados ilegíveis apagava a cópia | perda do conteúdo | só um administrador no criativo pode quebrar; explosões também não apagam |
| Máquinas com dados ilegíveis aceitavam itens de funis | os itens sumiam ao salvar | recusam |
| Inventário salvo com tamanho inventado | travava ou ocupava memória sem limite | recusado |
| Caixa a granel e reservatório aceitavam qualquer quantidade salva | bilhões de itens num bloco | limite da maior configuração permitida |
| Duas estruturas salvas com a mesma identidade | uma apagava a outra | a repetida é guardada à parte |
| Arquivo de estruturas estragado | todas sumiriam em silêncio | volta a última cópia boa |
| Telas sem limite de pedidos | um cliente alterado podia sobrecarregar o servidor | limite por jogador |

Os problemas de duplicação e perda só apareciam com dados corrompidos ou de versão diferente, não no uso normal.

## Pacotes do cliente
| Pacote | Conferido no servidor |
|---|---|
| Ler painel, ler mesa | ritmo, distância, bloco carregado, permissão |
| Sentar | ritmo, assento existe, está livre, distância, jogador vivo |
| Teclas | ritmo, é mesmo o piloto; cada valor vira −1, 0 ou 1 |

Limites: 5 pedidos por segundo (20 seguidos) e 20 teclas por segundo (40 seguidas). O que passa disso é ignorado, sem expulsar o jogador.

## Cópia de segurança das estruturas móveis
Uma estrutura montada só existe em `data/mechanica_structures.dat`, na pasta do mundo.

- `mechanica_structures.dat.bak`: última cópia boa, refeita ao montar, desmontar e salvar o mundo.
- `mechanica_structures.dat.corrupted1`: arquivo estragado, guardado para recuperação manual.

**Para apagar as estruturas de propósito, apague também o `.bak`**, senão ele volta.

## Bloco com dados ilegíveis
Aparece "Dados ilegíveis: guardados sem alteração". Acontece com dado corrompido ou mundo salvo por versão mais nova do mod. O registro do servidor diz a posição e o motivo. Voltar à versão certa do mod recupera o bloco.

## Código
`network.RequestLimiter` e `PacketGuard`, `data.backup.FileGuard`, `data.PersistentBlockEntity`, `data.InventoryData`, `world.access.AccessControl`.

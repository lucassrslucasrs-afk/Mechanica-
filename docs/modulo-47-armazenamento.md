# Módulo 47 — Armazenamento industrial

| Bloco | O que guarda |
|---|---|
| Contêiner | 54 compartimentos, com a janela de baú duplo do jogo |
| Caixa a granel | 64 pilhas de **um** item só; o item aparece na frente |
| Reservatório | 16 baldes de um líquido |
| Central de armazém | nada; junta os contêineres e caixas encostados num inventário só |

**Os três primeiros levam o conteúdo junto** quando você quebra o bloco: ele fica dentro do item e volta ao colocar. O medidor na frente mostra o nível, e um comparador lê como num baú.

## Uso
| Bloco | Mão vazia | Com item | Agachado, mão vazia |
|---|---|---|---|
| Contêiner | abre | abre | abre |
| Caixa a granel | tira uma pilha | guarda a pilha | trava o tipo, mesmo vazia |
| Reservatório | mostra o nível | balde enche ou esvazia | mostra o nível |
| Central | mostra blocos, itens e quanto está cheio | guarda no melhor lugar | organiza |

## Armazém
Encoste contêineres e caixas (e, desde o Módulo 48, baús e barris) na central ou uns nos outros, até 64 blocos. Esteiras, funis e carregadores ligados à central usam tudo como um inventário só. Cada item vai:
1. para uma caixa que já tem aquele item;
2. para junto dos iguais, nos contêineres;
3. para um espaço vazio num contêiner.

Uma caixa vazia nunca é escolhida sozinha: ponha o primeiro item nela para reservá-la.

**Organizar** leva às caixas o que é delas, junta pilhas incompletas e ordena por nome.

## Reservatórios
Empilhados, o líquido escorre para o de baixo. A pressão no fundo é a real: atmosfera + densidade × gravidade × altura de líquido acima. O sensor do Módulo 41 agora lê **pressão**, temperatura e nível.

## Configuração (`mechanica-server.toml`, seção `storage`)
| Opção | Padrão | Faixa |
|---|---|---|
| `binStacks` | 64 | 1 a 4096 |
| `tankBuckets` | 16 | 1 a 1024 (vale ao recarregar o mundo) |
| `warehouseBlocks` | 64 | 1 a 512 |

Diminuir nunca apaga nada: o que passou do limite fica, e só não entra mais.

## Arquitetura
- `storage.bulk` (Java puro): `BulkStore`, `StackPacking`, `BlockCluster`, `LiquidColumn`, `StorageKind`.
- `storage.minecraft`: `StorageBlock(Entity)` comum, `ContainerBlockEntity` + `ContainerMenu`, `BinBlockEntity`, `TankBlockEntity`, `WarehouseBlock(Entity)`.
- O componente de item `mechanica:stored` leva o mesmo NBT versionado do bloco. Dados que não puderem ser lidos também vão junto, intactos.
- Um item que já carrega outros (contêiner cheio, caixa de shulker) não entra em outro: sem isso o tamanho do mundo salvo não teria limite.
- `config.StorageSettings` valida as capacidades.

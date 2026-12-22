# Relatório — Módulo 04 (Dados e persistência)

## Política de persistência (contrato do projeto)
- O ESTADO pertence à block entity. Redes mecânicas/elétricas/térmicas NÃO são serializadas: são reconstruídas da topologia ao carregar.
- Dados de nível (`SavedData`) ficam reservados para o que não pertence a blocos (estruturas móveis, Módulo 27+).
- Esquema versionado (inteiro >= 1) gravado em `MechanicaDataVersion`.
- Dados corrompidos, inválidos ou de versão MAIS NOVA nunca são destruídos: a block entity guarda cópia bruta, regrava intacta e recusa operar (`hasUnreadableData()`).

## Entregue
- `PersistentBlockEntity`: base com save/load versionados, migração, validação e preservação segura.
- `MigrationChain<T>`: cadeia de migração contígua (lacuna/duplicata falha ao construir; passo que falha vira `DataCorruptionException`; original não é alterado).
- `VersionCheck`, `DataCorruptionException`, `Validate` (finito, não negativo, faixas), `NbtKeys`.
- `InventoryData`: persistência de `ItemStackHandler`.

## Verificado (executado)
- `javac 21 -Xlint:all` na parte sem Minecraft: sem avisos.
- 22 testes (Módulos 01–04) com shim mínimo de JUnit: 22/22 passaram. Novos: versões, cadeia de migração, validação.

## NÃO verificado
- Compilação de `PersistentBlockEntity` e `InventoryData` (usam NeoForge/Minecraft) e de tudo que já estava pendente nos Módulos 01–03.
- Nenhum teste de save/load real de chunk, de corrupção em NBT real nem de descarga de chunk.

## APIs a confirmar no primeiro build
- `BlockEntity#saveAdditional/loadAdditional(CompoundTag, HolderLookup.Provider)` (assinaturas 1.21.1 de memória).
- `CompoundTag#merge`, `Tag.TAG_INT`, `Tag.TAG_COMPOUND`.
- `ItemStackHandler#serializeNBT(HolderLookup.Provider)` / `deserializeNBT(HolderLookup.Provider, CompoundTag)`.

## Limitações
- Nenhuma block entity concreta ainda usa a base (nada persistido de fato até as máquinas existirem).
- A migração só é gravada no próximo save (não chama `setChanged` no load).
- Persistência de redes/estruturas: decisão de arquitetura documentada, sem implementação (depende dos Módulos 14, 17 e 27).
- Dados no cliente (sync de BE para o cliente) não tratados aqui (Módulo 56).
- Deserialização de inventário pelo NeoForge não valida stacks individuais; itens inválidos seguem o comportamento do Minecraft.

# Relatório — Módulo 02 (Sistema central de registries)

## Entregue
- `MechanicaRegistration`: ponto único que liga todos os registries ao barramento do mod (chamado no construtor de `Mechanica`).
- DeferredRegisters vazios, prontos para uso: `ModBlocks`, `ModItems`, `ModBlockEntities`, `ModEntities`, `ModMenus`, `ModRecipeTypes`, `ModRecipeSerializers`, `ModCreativeTabs` (aba "main" que lista automaticamente `ModItems`).
- Registries PRÓPRIOS (extensíveis por addons, com `sync(true)`): tipos de energia, categorias de máquina, tipos de componente, instrumentos (`MechanicaRegistries` + `ModEnergyTypes`, `ModMachineCategories`, `ModComponentTypes`, `ModInstruments`).
- Elementos mínimos em `api.*` (`EnergyType`, `MachineCategory`, `ComponentType`, `InstrumentType`): apenas `translationKey`.
- `Ids.id(path)` + `IdValidator` (puro, testável): caminhos de id validados.
- Lang en_us / pt_br com o nome da aba.

## Verificado (executado)
- `javac 21 -Xlint:all` nas classes sem Minecraft (core, util, api): sem avisos.
- 7 testes (5 do Módulo 01 + 2 de `IdValidator`) com shim mínimo de JUnit: 7/7 passaram.

## NÃO verificado (sem acesso ao Maven do NeoForge)
- Compilação de todas as classes `registry/*`, `Mechanica`, `MechanicaClient`.
- Execução em cliente/servidor; ausência de erros de registro; aba criativa exibida.
- Módulo 01 também continua sem build real.

## APIs conferidas na documentação 1.21.1 (docs.neoforged.net)
`DeferredRegister.Blocks/Items`, `DeferredRegister#register(IEventBus)`, `NewRegistryEvent#register`, `ResourceKey.createRegistryKey`, `ResourceLocation.fromNamespaceAndPath`, `RegistryBuilder`.
## APIs NÃO confirmadas (checar no primeiro build)
- `new RegistryBuilder<>(key).sync(true).create()` (opção `sync` citada como "sincronizar ids inteiros", assinatura exata não lida).
- `DeferredRegister.create(ResourceKey, String)` com chave de registry customizado.
- `DeferredRegister#getEntries()` e `output.accept(holder.get())` na aba criativa.

## Limitações / pendências
- Materiais NÃO entram aqui: serão registry de datapack no Módulo 06 (precisa de Codec das propriedades; API `DataPackRegistryEvent.NewRegistry` ainda não verificada).
- A aba criativa fica vazia até existirem itens; ícone provisório (lingote de ferro).
- Nenhuma verificação de duplicidade além da do próprio mecanismo de registry (id duplicado dentro de um registry gera erro do jogo).

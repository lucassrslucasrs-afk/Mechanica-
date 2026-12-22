# Relatório — Módulo 05 (API e comunicação interna) — fecha a Etapa 01

## Entregue
- `MechanicaApi.API_LEVEL` e política de estabilidade (só métodos `default` dentro de um mesmo nível).
- Contratos (puros, sem Minecraft): `IEnergySource`, `IEnergyConsumer`, `IEnergyStorageNode`, `IMachine` + `MachineState`, `IComponent`, `IMaterial`, `IPhysicalBody`, `ISensor`, `IActuator`, `Quantity` (grandezas com unidade padrão), `INetwork` (com `topologyVersion` para recalcular só quando muda), `INetworkNode`, `IConnectable`, `NetworkDomain`, `Face`.
- `EnergyBuffer`: implementação de referência do contrato de armazenamento (simulate sem efeito, limites, conservação).
- `MechanicaCapabilities` (lado Minecraft): BlockCapabilities sided para fonte, consumidor, máquina, sensor e atuador, o mecanismo de descoberta entre sistemas vizinhos.
- Integrações opcionais: `OptionalIntegration` + `IntegrationManager` (só inicializa se o mod existe, isola falhas); ligado em `Mechanica.commonSetup` via `ModList.get()::isLoaded`. Nenhuma integração registrada ainda.

## Verificado (executado)
- `javac 21 -Xlint:all` em tudo sem Minecraft: sem avisos.
- 30 testes (Módulos 01–05) com shim mínimo de JUnit: 30/30 passaram. Novos: `EnergyBuffer` (simulate, limites, conservação em 1000 operações, argumentos inválidos), `IntegrationManager`, unidades únicas de `Quantity`.

## NÃO verificado
- Compilação de `MechanicaCapabilities` e `Mechanica` (NeoForge); nenhuma capability foi registrada em block entity (não existem ainda).
- Tudo dos Módulos 01–04 que depende do NeoForge continua sem build real.

## APIs a confirmar no primeiro build
- `BlockCapability.createSided(ResourceLocation, Class)` retornando `BlockCapability<T, Direction>`.
- `ModList#isLoaded(String)` e `ModList.get()` em `Mechanica`.

## Limitações / decisões abertas
- Contratos são MÍNIMOS de propósito: `IMachine`, `IComponent`, `IMaterial`, `IPhysicalBody` ganham métodos nos Módulos 07, 08, 28 e 36.
- Ainda não há "ledger" de energia entre domínios; os contratos só garantem conservação por operação. O ledger virá com os Módulos 13/16/18.
- Limite de potência de fontes/consumidores é responsabilidade do chamador (precisa de dt); a verificação vem com baterias (Módulo 19).
- Conversão `Face` <-> `Direction` ainda não existe.

## Critérios da Etapa 01 (status)
- Compila limpo: PENDENTE (sem Gradle/NeoForge neste ambiente).
- Cliente e servidor dedicado iniciam: PENDENTE.
- Registries sem duplicatas / save-load de dados de teste: lógica pura testada; integração PENDENTE.

# Documentação técnica

## Regra principal
A física e a lógica não conhecem o Minecraft e são testadas sem ele. Os pacotes chamados `minecraft` ligam a lógica ao jogo.

| Pacote | Conteúdo |
|---|---|
| `api` | contratos: redes, máquinas, sensores, atuadores |
| `physics` | matemática, corpos rígidos, colisão, aerodinâmica, propulsão |
| `mechanical`, `electrical`, `thermal`, `fluid` | redes de cada tipo de energia |
| `materials` | propriedades, resistência, desgaste |
| `industrial` | motores, processamento, metalurgia, usinagem, máquinas modulares |
| `automation` | sensores, atuadores, lógica, programas, painéis |
| `storage` | transporte, armazenamento, abastecimento |
| `structures` | seleção, montagem, física e pilotagem de estruturas |
| `world` | permissões e comércio |
| `data`, `network`, `config` | salvamento, pacotes, opções |
| `client` | telas e desenho; nunca citado pelo resto |
| `gametest` | testes dentro do jogo, fora do JAR |

Unidades internas: SI (metro, quilo, segundo, kelvin, joule, watt). Um tick são 0,05 s.

## Um tick
1. Cada máquina lê a rotação do eixo, trabalha e diz quanto pesa.
2. No fim do tick, a rede mecânica calcula as novas rotações.
3. As estruturas móveis avançam, com teto de tempo.

## Dados mudáveis por datapack
| Pasta em `data/<nome>/` | O quê |
|---|---|
| `mechanica/material` | materiais |
| `mechanica/process` | processamento |
| `mechanica/machining`, `cutting_tool` | usinagem |
| `mechanica/charge`, `alloy`, `casting`, `heat_treatment` | metalurgia |
| `recipe`, `advancement`, `loot_table`, `loot_modifiers` | como no jogo |

## Salvamento
Blocos herdam de `PersistentBlockEntity`: versão nos dados, migração e cópia preservada se a leitura falhar. Redes não são salvas; são refeitas ao carregar.

Cada módulo tem um documento `docs/modulo-NN-*.md` com fórmulas e decisões.

## Engenharia veicular (VEH-01 a VEH-12)
A lógica de cada parte fica em `structures/vehicle` (sem Minecraft, com testes próprios); os blocos e itens ficam em `structures/minecraft`. Um veículo é sempre montado com blocos comuns: o `VehicleBuilder` lê os blocos, monta um `Vehicle` e o `StructureManager` o simula no servidor.

| Módulo | Lógica | Blocos e itens |
|---|---|---|
| VEH-01 Estruturas e chassis | `ChassisGrade`, `FrameLoad` | `ChassisBlock`, `VehicleFrameBlock`, `ModularChassisBlock` |
| VEH-02 Rodas e pneus | `Tire`, `Wheel`, `WheelSpec`, `WheelLoads`, `Traction` | `WheelBlock`, `TireItem` |
| VEH-03 Esteiras | `TrackRole`, `TrackRow` | `TrackBlock`, `TrackItem` |
| VEH-04 Molas e amortecedores | `Spring`, `Damper` | `SpringItem`, `DamperItem` |
| VEH-05 Suspensões | `Suspension`, `SuspensionKind`, `Rig` | `SuspensionBlock` |
| VEH-06 Transmissões e diferenciais | `Gearbox`, `DriveBuilder`, `DriveLine`, `DriveSet`; `GearboxKind` e `Differential` da rede mecânica | `GearCaseBlock`, `DifferentialBlock` |
| VEH-07 Direção e freios | `Brake`, direção dentro de `Vehicle` | `SteeringBoxBlock`, `SteeringRodBlock`, `BrakeItem` |
| VEH-08 Hidráulica | `Hydraulics`, `HydraulicPart`, `HydraulicSpec`, `Articulation`, `Joint`, `Limbs`, `Digging` | `HydraulicBlock`, `JointBlock`, `BucketBlock`, `VehicleBuckets` |
| VEH-09 Visual | — | `BodyPanelBlock`, `TrimBlock`, `HeadlightBlock`, `TailLightBlock`, `ExhaustStackBlock` |
| VEH-10 Oficina | `VehicleSheet`, `VehicleBuilder.problems` | `WorkshopBlock`, `Workshop`, `PartSwap`, `ProjectRules`, `ProjectData`, `ChassisLibrary`; tela `client/structure/WorkshopScreen` |
| VEH-11 Física e compatibilidade | `Vehicle`, `VehicleParts`, `PartSpec`, `VehicleBuilder.Advice`; corpos em `physics` | `VehicleBlocks` |
| AER-01 Asas e cauda | `WingBuilder` (diedro, enflechamento, biplano), `WingBlock`, `Airfoil.swept`, `StabilityAnalysis` (com efeito diedro), `StabilityAssist.of`, `VehicleSheet.Airframe`, `WingSpec` | `AirfoilBlock` (`tilt`), `ControlSurfaceBlock` |
| AER-02 Helicóptero | `Rotor`, `RotorSpec`, `VehicleBuilder.engines` (rotor de disco único), `Vehicle.yawHeld`, `ThrustAllocator` | `RotorHubBlock`, `RotorBladeItem` |
| AER-03 Carga e estrutura | `AirframeLoad`, `VehicleSheet.Airframe` (peso máximo, carga útil), aviso `AIRFRAME_LIMIT`, conselho `TOO_HEAVY_FOR_WINGS` | `PartSwap` (famílias ROTOR e WING) |
| AER-04 Danos e pouso | `Airfoil.torn`, `WingBuilder` (blocos rasgados, `WingStrip.cells`), `Vehicle.tear`/`takeTorn`/`land`, `VehicleBuilder.Built.wingCells`, avisos `TORN_WING` e `HARD_LANDING` | `AirfoilBlock` (`torn`), `StructureManager.tear`, `VehicleInspection.wear` |
| VEH-12 Otimização e multiplayer | — | `StructureManager` (veículo parado dorme; teto de tempo por tick), `StructureNetwork` e `sync` (o servidor calcula, os clientes só desenham), `PacketGuard` |

Força: a rotação vem da mesma rede mecânica das máquinas (W, N·m, RPM, J). Não há um segundo sistema de energia; perdas de cada caixa e diferencial estão nos próprios tipos.

### Como acrescentar
- **Pneu ou esteira:** uma linha em `Tire`, mais textura e nome. O item e o encaixe vêm sozinhos.
- **Mola, amortecedor ou freio:** uma linha em `Spring`, `Damper` ou `Brake`.
- **Chassi pronto da oficina:** um JSON em `data/<mod>/vehicle_chassis/`, com `order` e `blocks` (`"x y z": "bloco[propriedades]"`, frente para o norte, `y = 0` embaixo). Um datapack pode acrescentar ou trocar os do mod; o nome vem da chave `chassis.<mod>.<arquivo>`.
- **Acabamento:** um tipo em `TrimBlock.Kind` com peso e caixa, e o modelo nos três materiais.
- **Ferramenta na ponta de um braço** (broca, garra): um bloco como `BucketBlock`, lido por `VehicleBuckets`; o braço já dá posição, força e óleo.

### Salvamento dos veículos
Um veículo montado é salvo em `data/mechanica_structures.dat` com os blocos e os dados de cada um. A cada poucos segundos, e antes de desmontar, o desgaste de pneus, molas, amortecedores e freios, o óleo, a pressão do ar e os ângulos dos braços voltam para os dados dos blocos. Projetos da oficina ficam em `data/mechanica_projects.dat`; um projeto ilegível é guardado intacto.

# Relatório — Módulo 24 (Fluidos e pressão)

## Entregue
Pacote `com.mechanica.fluid`: `FluidPhase`, `FluidProperties`, `FluidDefinition`, `FluidCodecs`, `TankSpec`, `PipeSpec`, `PumpSpec`, `FlowLaw`, `FluidNetwork`, `FluidCluster`, `FluidNode`, `FluidPipe`, `TankState`, `PipeState`, `FluidContents`, `FluidContentsNbt`, `FluidHeatExchange`. Registry de datapack `mechanica:fluid` com água, lava e ar; traduções pt_br e en_us. Modelo: `docs/modulo-24-fluidos-pressao.md`.

Em código anterior: duas constantes em `physics.Constants` e o novo registry em `MechanicaRegistries`.

Dependências: Módulos 02, 04, 05, 17 (`SpdSolver`) e 22.

## Verificado (executado)
- `javac --release 21 -Xlint:all` sem avisos no código sem NeoForge e sem JOML.
- 287 testes com shim mínimo de JUnit: 287/287 (22 novos): fator de atrito contra 64/Re e Colebrook (até 4 %); Hagen-Poiseuille; coluna de líquido; ar comprimido; gás ideal; vasos comunicantes; água não sobe sozinha; esvaziamento contra Torricelli; tubos em paralelo e em série; bomba, retenção e tanque vazio; viscosidade; equilíbrio de gás; sobrepressão; mistura de temperaturas; trocador de calor; 300 redes aleatórias com massa e energia fechadas; remoção; persistência; dados embutidos; entradas inválidas.
- **Falha achada em revisão, com todos os testes passando**: em 9 de cerca de 17 500 passos o solver parava sem convergir, um deles com erro grande (tanque cheio com a retenção fechando). Causas: direção de busca quase infinita em nós sem derivada e perda de precisão perto do nível zero. Corrigidas as duas; os testes passaram a exigir zero passos sem convergência.
- Medição informal (2 núcleos), por tick com fluxo ativo: 16 tanques ≈ 0,18 ms; 64 ≈ 0,44 ms; 200 ≈ 0,64 ms.
- `FluidContentsNbt`: só sintaxe e tipos, contra stubs escritos de memória.

## NÃO verificado
- Build real com NeoForge, pendente desde o Módulo 01. `FluidCodecs` e o registro do datapack não foram compilados.
- 24 testes anteriores que usam JOML não rodaram nesta sessão (código não alterado).
- Nenhum bloco de tubo, tanque ou bomba existe; não há adaptador para `IFluidHandler` do NeoForge.

## Limitações
- Fluidos com propriedades constantes; sem mudança de fase (Módulo 25), dilatação ou golpe de aríete.
- Gás sem efeito da altura, sem limite de vazão sônica e sem aquecimento por compressão. Não há compressor.
- Todos os tubos saem da base do reservatório.
- O atrito e a perda da bomba não aquecem o fluido.
- Sobrepressão é só sinalizada; ruptura e alívio ficam para o Módulo 25.

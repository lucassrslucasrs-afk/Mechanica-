# Relatório — Módulo 31 (Propulsão)

Iniciado a pedido do usuário **antes** da aprovação da Etapa 06 no jogo, que o prompt exige. Os Módulos 26 a 30 continuam sem teste no Minecraft.

## Entregue
`AirState`, `PropellerSpec`, `PropellerState`, `Propeller`, `RotorMount`, `WheelTraction`, `Governor`, `SteamNozzle`. Fluxo de compilação no GitHub Actions e `mavenCentral()` no `build.gradle`, de onde vêm o JUnit e a JOML dos testes.

Dependências: Módulos 12 a 15, 25 e 28.

## Verificado (executado)
- 419 testes com shim mínimo de JUnit e substituto da JOML: 419/419 (13 novos): rendimento contra o limite de Froude; escala com rotação, tamanho e ar; inversão e catavento; nenhuma condição cria energia; decolagem só com empuxo acima do peso; reação e contrarrotação; precessão; vento; motor, rede mecânica, hélice e veículo até a velocidade de equilíbrio; jato com massa e energia fechadas; rodas; regulador.
- **Erro achado por teste e corrigido**: o atrito das pás estava quase três vezes acima do valor teórico.

## NÃO verificado
- Build com NeoForge e JOML reais. O fluxo do GitHub ainda não foi executado.
- Nenhum bloco de motor, hélice ou roda existe.

## Limitações
- Descendo sobre a própria esteira, a potência é aproximada e o anel de vórtices não é modelado.
- A força lateral no disco e o efeito solo não são modelados.
- `WheelTraction` só calcula a força; achar o chão sob a roda fica para o veículo.

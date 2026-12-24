# Perdas, atrito e inércia (Módulo 15)

## Modelo
Cada agrupamento acoplado é reduzido a um único eixo de referência (razões ρᵢ = ωᵢ/ω_ref, árvore BFS):

**J_ef · dω_ref/dt = N(ω_ref)**, com **J_ef = Σ Jᵢ ρᵢ²** e N o torque líquido refletido (fontes − cargas − atrito − perdas).

- **Inércia**: `NodeSpec.withInertia(J)` (kg·m²). Inércias refletidas pelo quadrado da razão: um volante de 3 kg·m² atrás de um redutor 2:1 pesa 0,75 kg·m² no eixo do motor (testado).
- **Atrito**: `Friction(Coulomb, viscoso)` por nó; é somado à carga do nó. O atrito de Coulomb também é o de descolamento. O sentido do atrito segue o sentido do movimento; o eixo para (não inverte) quando a velocidade chega a zero.
- **Perdas de transmissão**: `connect(a, b, razão, eficiência)`. A potência que atravessa uma ligação é multiplicada por η no sentido normal: se a subárvore filha fornece potência o pai recebe η·P; se absorve, o pai precisa fornecer P/η. A perda de cada ligação é a diferença (`NodeState.lossWatts`). Eficiências em cadeia se multiplicam.
- **Cargas variáveis**: `setLoad` / `setInputPower` / `setFriction` / `setInertia` marcam o nó; o agrupamento é reconstruído conservando a velocidade.

## Duas formas de resolver
- `solve()`: quase-estática. Leva os agrupamentos afetados direto ao regime permanente (ignora inércia).
- `advance(dt)`: dinâmica. Integra por RK4 só os agrupamentos que ainda não estão em regime; um agrupamento sai da lista ativa quando o torque líquido refletido some (|N| ≤ 1e-9 N·m) ou quando não há torque para pô-lo em movimento. Agrupamentos em regime custam zero por tick.
- Ao juntar ou separar agrupamentos (embreagem), a velocidade é reprojetada conservando o **momento angular refletido** (Σ Jᵢ ρᵢ ωᵢ): engatar um volante girando em outro parado dissipa energia (½ J₁ω₀² · J₂/(J₁+J₂)) e conserva L.
- Agrupamentos sem inércia (J_ef = 0) respondem instantaneamente (regime).

## Estados
Como no Módulo 14. OVERLOAD é decidido pelo torque da fonte **em regime** (não por picos de partida).

## Aproximações
Curva de motor linear; eficiência de cada ligação constante; atrito de Coulomb ideal (sem efeito Stribeck); eixos rígidos (sem elasticidade de torção); árvore BFS para as perdas (circuitos fechados consistentes ficam fora da árvore e não geram perdas próprias).

## Depois: freio de eixos sem fonte
No jogo, um agrupamento sem nenhuma fonte com potência freia sozinho (`IdleBrake`): espera 0,25 s e para em cerca de 2 s, com qualquer quantidade de peças. Só o atrito levava de 50 s a um minuto e meio. Enquanto uma fonte empurra, nada muda.

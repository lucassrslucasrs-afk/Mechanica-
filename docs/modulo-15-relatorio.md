# Relatório — Módulo 15 (Perdas, atrito e inércia) — fecha a Etapa 03

## Entregue
`Friction`; `NodeSpec` com inércia e atrito; ligações com eficiência; `ClusterModel` (substitui `ClusterSolver`: perdas por ligação, inércia refletida, dinâmica por RK4, estado estacionário); `MechanicalNetwork.advance(dt)`, `setSpeed`, `setFriction`, `setInertia`, `totalKineticEnergy`, `clusterStepCount`; `NodeState.lossWatts`. Modelo: `docs/modulo-15-perdas-atrito-inercia.md`.

## Verificado (executado)
- `javac 21 -Xlint:all` sem avisos; 151 testes (Módulos 01–15) com shim mínimo de JUnit: 151/151; os 133 testes anteriores continuam passando sem alteração depois da reescrita do solucionador.
- 18 testes novos de dinâmica e perdas: partida exponencial contra a fórmula (τ = J/(T₀/ω_vazio + b)); regime e agrupamentos em regime não custam passos; parada por atrito de Coulomb em tempo exato (10 rad/s, J=2, 0,5 N·m → 40 s) e permanece parado; decaimento viscoso exponencial com energia cinética decrescente; volante sem atrito mantém a velocidade; motor desligado desacelera; inércia refletida define a constante de tempo (9,5 s); mudança de carga leva ao novo equilíbrio sem saltos (velocidade nunca sobe ao aumentar a carga); carga impossível de partir para o motor; embreagem conserva o momento angular (também por redutor) e dissipa a energia esperada; separar um agrupamento mantém as velocidades; perdas contra a solução analítica (ω = 78,26 rad/s, carga recebe η·P, balanço de potência exato); eficiências em cadeia se multiplicam (0,95³); varredura de razões {0,25; 0,5; 1; 2; 4; −0,5; −2} com η ∈ {1; 0,92} verifica cinemática, P_carga = −η·P_motor, balanço de perdas e multiplicação de torque; menor eficiência nunca aumenta a velocidade; taxa de variação da energia cinética = potência líquida − perdas.
- Falhas reais que os testes acharam e foram corrigidas: (1) o atrito invertia de sentido dentro dos subpassos da RK4 quando a velocidade chegava a zero, e o eixo ficava "vibrando" em 8e-4 rad/s em vez de parar; agora o sentido do movimento é fixo durante o passo e o eixo para; (2) minha expectativa de status em alguns testes estava errada (cargas refletidas por razão 2 sobrecarregam o motor), corrigida para aceitar NORMAL ou OVERLOAD.

## NÃO verificado
- Nenhum bloco usa a rede; a ligação com o mundo continua pendente.
- Os módulos que dependem do NeoForge (01–06 e partes de 08–10) seguem sem build real.
- Passos grandes (dt ≫ τ) não foram estudados; o RK4 é estável nos testes com dt = 0,01 s.

## Limitações
- Atrito de Coulomb ideal; eixos rígidos; perdas calculadas na árvore BFS.
- A potência de entrada das fontes é um parâmetro externo (virá da rede elétrica/térmica).
- Cada mudança reconstrói o agrupamento inteiro: O(nós) por mudança, mais 200 avaliações do solver de regime.
- Mudar parâmetros de um agrupamento em regime o reaquece (volta a integrar) até estabilizar.

## Estado da Etapa 03
Código dos Módulos 11 a 15 completo. Critérios de build e execução no jogo continuam pendentes junto com a Etapa 01.

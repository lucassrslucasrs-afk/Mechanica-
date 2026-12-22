# Redes mecânicas (Módulo 14)

## Modelo
Grafo de nós (eixos, engrenagens, máquinas) ligados por **razões de velocidade** ω_b = razão × ω_a (com sinal). Cada nó pode ser passivo, fonte (`TorqueSource`, com potência de entrada e sentido de acionamento) e/ou carga (`LoadProfile`). Ligações podem ser desengatadas (embreagem). `Gearing` fornece as razões: engrenagem externa (−dentesA/dentesB), interna (+), correia aberta/cruzada, acoplamento/cardã/embreagem (1), redutor e multiplicador.

## Solução por agrupamento (regime permanente, transmissão ideal)
1. BFS a partir de um nó dá ρᵢ = ωᵢ/ω_ref. Um circuito fechado com razões inconsistentes (ex.: 3 engrenagens em triângulo, ou 2·2·2 ≠ 1) torna o agrupamento **JAMMED** (travado, tudo parado).
2. Sem fonte: IDLE. Fontes sem potência de entrada: UNPOWERED. Torque líquido de partida ≤ resistência estática refletida: STALLED.
3. Caso contrário o sentido do torque líquido define o sentido de rotação e a velocidade de equilíbrio é a raiz única de g(u) = Σ fontes (sinal·ρ)·T(·) − Σ cargas |ρ|·T_carga(|ρ|u) (bisseção), com g não crescente.
4. Na raiz, a soma das potências dos nós é zero (conservação, testada). Alguma fonte acima do torque nominal: OVERLOAD.
5. Por nó: ω, torque no eixo, potência (positiva fornece, negativa absorve).

## Mudanças de topologia sem recalcular tudo
- Cada mudança estrutural (nó, ligação, engate) incrementa `topologyVersion` e marca só os nós afetados como "sujos".
- `solve()` resolve apenas os agrupamentos que contêm nós sujos; os demais mantêm o resultado em cache (testado: o outro agrupamento devolve o MESMO objeto e o contador não sobe). Mudar parâmetro (potência de entrada, carga) marca o nó sujo mas não altera a topologia.
- `state(id)` falha se houver alteração pendente: o chamador precisa chamar `solve()`.
- `maxNodes` (de `ServerSettings.maxNetworkNodes`) limita o tamanho da rede.

## Escopo
Perdas, atrito e inércia (e a dinâmica de partida/parada): Módulo 15, que estende esta rede.

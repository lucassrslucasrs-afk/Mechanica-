# Relatório — Módulo 14 (Redes mecânicas)

## Entregue
`MechanicalNetwork` (implementa `INetwork`), `NodeSpec`, `NodeState`, `ClusterStatus`, `Gearing`, `ClusterSolver` em `com.mechanica.mechanical`. Modelo: `docs/modulo-14-redes-mecanicas.md`. Usa `TorqueSource` e `LoadProfile` do Módulo 13.

## Verificado (executado)
- `javac 21 -Xlint:all` sem avisos; 133 testes (Módulos 01–14) com shim mínimo de JUnit: 133/133. Novos (14): redutor 2:1 contra solução analítica (ω = 80/40 rad/s, torque da carga dobrado); sobrecarga do motor; engrenagem externa inverte o sentido; razões comuns; dois motores dividem a carga (ω = 2T₀/(b+2T₀/ω_vazio)); fonte com sentido de acionamento negativo; triângulo de engrenagens e razões inconsistentes travam, anel de 4 engrenagens funciona; embreagem separa e reúne a rede; só os agrupamentos afetados são recalculados (objeto em cache idêntico, contador); remoção e desconexão atualizam vizinhos; travado, sem potência e ocioso; cadeia de 4002 nós resolvida em < 2 s com razões corretas; contrato `INetwork`; operações inválidas. A soma das potências dos nós é zero em todos os casos testados (conservação com transmissão ideal).
- Dois testes meus tinham expectativa errada (carga viscosa que de fato sobrecarrega o motor); o código estava correto e corrigi os testes.

## NÃO verificado
- Nenhum bloco/block entity usa a rede ainda; a ligação com o mundo (faces, vizinhança, descarregamento de chunks) virá com os blocos mecânicos.
- Persistência da rede: pelo contrato do Módulo 04, a rede é reconstruída da topologia ao carregar; isso ainda não está implementado.
- Os módulos que dependem do NeoForge (01–06 e partes de 08–10) seguem sem build real.

## Limitações
- Transmissão ideal e regime permanente: sem perdas, atrito, inércia nem transitórios (Módulo 15).
- Eficiência por ligação não existe ainda; `Transmission` do Módulo 13 não é usada pela rede.
- Cada agrupamento é recalculado por inteiro quando qualquer nó muda (não há solução incremental dentro do agrupamento). Para redes grandes de um só agrupamento o custo é O(nós) por mudança.
- A raiz de referência para o sentido é o torque líquido de partida; carga que "empurra" a rede (regeneração) não é modelada além do torque das fontes.

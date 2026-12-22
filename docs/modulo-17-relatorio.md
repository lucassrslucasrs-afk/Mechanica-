# Relatório — Módulo 17 (Redes elétricas)

## Entregue
`ElectricalNetwork` (implementa `INetwork`), `ElectricalCluster`, `SpdSolver`, `CableSpec`, `ElectricalLoad`, `ElectricalNodeSpec`, `NodeElectricalState`, `CableState`, `ClusterReport`, `ElectricalStatus` em `com.mechanica.electrical`. Modelo: `docs/modulo-17-redes-eletricas.md`.

## Verificado (executado)
- `javac 21 -Xlint:all` sem avisos; 177 testes (Módulos 01–17) com shim mínimo de JUnit: 177/177. Novos (16): laço simples idêntico ao `SeriesCircuit` do Módulo 16 (tensões, correntes, perdas, eficiência) e balanço de energia; carga de potência constante e brownout proporcional (atendido entre 70 e 72 W de 100 W pedidos, limite físico de 72 W); malha triangular simétrica sem corrente no ramo equilibrado e tensões contra a fórmula; duas fontes dividem a carga; fontes com EMFs diferentes trocam corrente de circulação (20 A); interruptor separa a rede (lado sem fonte DEAD, fonte a vazio) e religa; agrupamento sem fonte morto com demanda informada; só o agrupamento afetado é recalculado (objeto em cache idêntico); cabo sobrecarregado sinalizado (fração 1,2); malha mista com duas fontes e três demandas (do folgado ao colapso): balanço de energia e lei de Kirchhoff; cadeia de 301 nós (caminho iterativo) bate com a fórmula e roda em < 3 s; queda de tensão monotônica ao longo de uma linha; concordância com o Módulo 16 em transmissão de alta e baixa tensão; cabo calculado pela condutividade do Módulo 07 (1,678 Ω); remoção e desconexão; limites e validações.
- Erro meu no teste, corrigido: usei demanda de 5 kW esperando colapso, mas esta rede suporta mais de 12 kW; o código estava certo e subi a demanda para 20 kW.

## NÃO verificado
- Nenhum bloco usa a rede ainda (cabos como blocos, conexões por face, descarregamento de chunks).
- A ligação com `IEnergySource`/`IEnergyConsumer` (Módulo 05) e com geradores e baterias vem nos Módulos 18 e 19.
- Os módulos que dependem do NeoForge (01–06 e partes de 08–10) seguem sem build real.

## Limitações
- Corrente contínua e regime permanente; retorno por terra comum (um condutor por cabo).
- Um agrupamento inteiro é recalculado quando qualquer nó dele muda (custo O(n³) denso até 128 nós, depois iterativo).
- O brownout reduz todas as cargas de potência constante pela mesma fração; não há prioridade entre cargas.
- Convergência do ponto fixo perto do limite de colapso é lenta; a bisseção é conservadora e o atendido pode ficar levemente abaixo do máximo teórico.
- Sem dependência da resistência com a temperatura.

# Relatório — Módulo 22 (Transferência de calor)

## Entregue
`HeatTransferMath`, `ConvectionMode`, `SurfaceFinish`, `InsulationLayer`, `SurfaceExchange`, `ThermalNetwork`, `ThermalCluster`, `ThermalClusterReport` em `com.mechanica.thermal.transfer`; `Constants.STEFAN_BOLTZMANN`. Modelo: `docs/modulo-22-transferencia-calor.md`.

Alteração em código anterior: `SpdSolver` movido de `electrical` para `physics.math` (público), sem mudança de algoritmo.

Dependências: Módulos 05 (`INetwork`), 07 (materiais), 17 (`SpdSolver`) e 21.

## Verificado (executado)
- `javac --release 21 -Xlint:all` sem avisos no código que não depende de NeoForge nem de JOML.
- 251 testes com shim mínimo de JUnit: 251/251. São 27 novos e 224 anteriores.
  - Leis: Fourier e material; Stefan-Boltzmann; ordem dos modos de convecção; balanço na face externa do isolamento; derivada contra diferença finita; limites do refrigerante; Biot.
  - Rede: dois corpos contra a solução analítica; igualdade com o `ThermalSystem`; radiação contra RK4; passos enormes estáveis; 30 redes aleatórias com energia fechada (1e-9 relativo) e sem temperaturas fora da faixa; parede com perfil linear; cobre contra madeira; isolamento e refrigeração; repouso e despertar; divisão de agrupamentos; limiares; 400 corpos com solver iterativo; restauração; limite de corpos; entradas inválidas.
  - Integração: perda I²R de um cabo da `ElectricalNetwork` aquece o cabo; em sobrecarga ele passa da temperatura máxima do cobre e dispara o alarme.
- Medição informal neste ambiente (2 núcleos), por chamada de `advance` com agrupamento ativo: 16 corpos com radiação ≈ 0,08 ms; 64 ≈ 0,3 ms; 128 ≈ 1,4 a 2,0 ms.

## NÃO verificado
- 24 testes anteriores que usam JOML (`AngularMathTest`, `FrameTest`, `RotationTest`) não rodaram nesta sessão, por falta do JAR. Os arquivos que eles testam não foram alterados.
- Build real com Gradle e NeoForge: não executado (sem acesso aos repositórios Maven). Segue pendente desde o Módulo 01.
- Nenhum bloco usa a rede térmica; a leitura de bioma, altitude e blocos vizinhos não existe ainda.

## Limitações
- Cada corpo tem temperatura uniforme; não há mudança de fase.
- Radiação só entre corpo e ambiente, não de corpo para corpo.
- h constante por modo.
- Mudar a potência de um corpo remonta o agrupamento inteiro; máquinas com potência variável devem atualizar a rede em intervalos, não a cada tick.
- Um agrupamento em repouso pode ficar até 0,01 K do regime; um limiar dentro dessa folga pode não disparar.
- Baterias (Módulo 19) e elementos de proteção (Módulo 20) mantêm modelos térmicos próprios.
- Restauração após descarregamento considera o corpo isolado dos vizinhos.

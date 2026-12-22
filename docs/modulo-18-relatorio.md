# Relatório — Módulo 18 (Geradores e conversão)

## Entregue
`ConversionModel` + `ConversionResult`, `DcGenerator` + `GeneratorStatus`, `PowerPlant` + `PlantSolution` em `com.mechanica.electrical.generator`. Modelo: `docs/modulo-18-geradores.md`.

## Verificado (executado)
- `javac 21 -Xlint:all` sem avisos; 192 testes (Módulos 01–18) com shim mínimo de JUnit: 192/192. Novos (15):
  - conversor térmico (eficiência 35 % na nominal, crescente com a carga), máquina elétrica com pico em carga parcial, limiar de partida, limite de pico com o excesso registrado como não aproveitado, saída nunca maior que a entrada, inversa consistente para três mixes de perdas;
  - gerador CC: EMF, torque, estados, sem EMF parado;
  - grupo gerador contra a forma fechada (ω = 66,67 rad/s, 200 W na carga, 30 V, eficiência global 90 %) com a cadeia de conservação mecânica → elétrica; **concordância com o `DriveSolver` do Módulo 13** usando a carga mecânica equivalente (verificação cruzada entre dois caminhos independentes); efeito da caixa de razão 2 e eficiência 0,95 contra a fórmula; atrito; carga de potência constante estabiliza no mesmo ponto da resistiva; demanda acima do limite colapsa e ainda conserva a energia; sem potência de entrada ou com atrito de partida maior que o torque, não há saída; alimentação fraca respeita o limite de potência da fonte; sobrecarga e sobrevelocidade sinalizadas; 80 combinações de razão, eficiência, atrito e carga conservam a energia (contador exige ≥ 70 casos efetivamente verificados);
  - parâmetros inválidos.
- A primeira versão do conversor usava perdas só quadráticas, o que dava eficiência máxima em carga baixíssima mesmo para uma máquina térmica de 35 %: irrealista. Adicionei a parcela de perdas proporcionais e o parâmetro `quadraticLossShare`, e os testes cobrem os dois regimes.

## NÃO verificado
- Nenhum bloco gerador existe; a fonte do `PowerPlant` é um `TorqueSource` abstrato.
- O acoplamento geral entre `MechanicalNetwork` e `ElectricalNetwork` (vários geradores, dinâmica) não foi implementado, só o grupo gerador isolado em regime permanente.
- Os módulos que dependem do NeoForge (01–06 e partes de 08–10) seguem sem build real.

## Limitações
- Regime permanente; sem transitórios do gerador (indutância da armadura) nem excitação de campo.
- Só corrente contínua; sem alternador nem retificador.
- Razão da caixa deve ser positiva (sem inversão de sentido).
- A varredura de 400 pontos para achar a raiz estável pode, em teoria, pular duas raízes muito próximas; os testes não encontraram esse caso.
- Térmica → elétrica existe como conversor genérico; os blocos de combustão, caldeira e turbina virão na Etapa 05.

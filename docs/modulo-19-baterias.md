# Baterias e armazenamento (Módulo 19)

## Especificação (`BatterySpec`)
Capacidade (J), potência máxima de carga e de descarga (W), eficiência de carga η_c e de descarga η_d, tensão nominal (V), resistência interna (Ω), autodescarga (1/s), massa térmica (J/K), resfriamento (W/K), janela de temperatura, perda de capacidade por ciclo completo equivalente e saúde de fim de vida.

## Estado (`BatteryState`)
Energia armazenada, temperatura, saúde (capacidade útil / nova) e energia total movimentada. Validado ao ser lido do disco; `BatteryStateNbt` grava e lê em NBT para uso dentro de `PersistentBlockEntity`.

## Física de um passo (`Battery.step`)
Convenção: potência positiva = descarga, negativa = carga.
1. Autodescarga: E ← E·e^(−s·dt) (só no modo passivo).
2. Limite de potência = potência máxima × fator da janela de temperatura (1 na faixa plena; cai linearmente a 0 nos cortes frio e quente, onde a bateria desliga). Também limitada pela energia disponível (descarga) ou pelo espaço livre (carga).
3. Carga: E += η_c·P·dt; perda (1 − η_c)·P. Descarga: E −= P·dt/η_d; perda (1/η_d − 1)·P.
4. Temperatura relaxa exponencialmente: T(t) = T∞ + (T₀ − T∞)·e^(−h·t/C), T∞ = T_amb + P_calor/h.
5. Envelhecimento: perda de saúde = fade·(energia movimentada / 2·capacidade)·fator de temperatura (1 até o fim da faixa plena, 1 + 9x² até 10× no corte quente).
6. Saúde ≤ fim de vida: inoperante (`WORN_OUT`); a condição segue as classes do Módulo 10 (Nova, Boa, Desgastada, Crítica, Inoperante).

Motivos de limitação (`BatteryLimit`): POWER, CAPACITY, EMPTY, FULL, TEMPERATURE, PORT_MODE, WORN_OUT.

## Tensão e rede elétrica
Tensão em circuito aberto linear no estado de carga: 0,9 a 1,1 da nominal. `Battery.sourceModel` entrega o equivalente (E, r) para a `ElectricalNetwork` do Módulo 17. Com uma fonte de tensão maior ligada ao nó da bateria a corrente da fonte fica negativa, e isso é a carga. No acoplamento, passa-se ao passo a potência na EMF (E·I) e o calor I²·r, porque as perdas na resistência interna já estão na solução da rede (testado: a energia retirada do armazenamento fecha com a potência entregue mais as perdas).

## Conexões e bancos
- `PortMode`: INPUT_ONLY, OUTPUT_ONLY, BIDIRECTIONAL.
- `BatterySpec.bank(série, paralelo)`: tensão × série; capacidade, potências, massa térmica e resfriamento × série × paralelo; resistência interna × série/paralelo.

## Contrato do Módulo 05
`BatteryStorageNode` implementa `IEnergyStorageNode`: cada chamada é a troca de um tick (potência = joules / tick), com limite de potência, eficiências e capacidade; `tick()` aplica autodescarga e relaxamento térmico uma vez por tick.

## Níveis (`BatteryTier`, valores de gameplay)
| Nível | Capacidade | Carga máx. | Descarga máx. | η carga/descarga | Tensão |
|---|---|---|---|---|---|
| Básica | 1 MJ | 1,5 kW | 2 kW | 0,85 / 0,90 | 12 V |
| Avançada | 5 MJ | 6 kW | 8 kW | 0,90 / 0,93 | 48 V |
| Industrial | 20 MJ | 20 kW | 25 kW | 0,94 / 0,96 | 96 V |
Os materiais vanilla de cada nível serão definidos nos Módulos 53 e 54.

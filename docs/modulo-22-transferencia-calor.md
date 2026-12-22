# Transferência de calor (Módulo 22)

Pacote `com.mechanica.thermal.transfer`. Tudo em SI; condutâncias em W/K, fluxo = G·(T_quente − T_frio).

## Leis
| Mecanismo | Fórmula | Código |
|---|---|---|
| Condução (Fourier) | G = k·A/L | `HeatTransferMath.conduction` |
| Corpos encostados | 1/G = 1/G_a + 1/G_b (centro até a face de cada um) | `betweenBodies` |
| Convecção (Newton) | G = h·A | `convection`, `ConvectionMode` |
| Radiação (corpo cinza, vizinhança grande) | Q = ε·σ·A·(T⁴ − T_v⁴), σ = 5,670374419·10⁻⁸ | `radiation`, `SurfaceFinish` |
| Isolamento | G_iso = A / Σ(L/k), em série com a superfície externa | `InsulationLayer`, `SurfaceExchange.insulated` |
| Refrigerante em circulação | G = ṁ·c_p·(1 − e^(−UA/(ṁ·c_p))), em relação à temperatura de entrada | `coolantStream` |
| Número de Biot | Bi = h·(V/A)/k; acima de 0,1, dividir o corpo em partes | `biot` |

A condutividade e a capacidade térmica vêm dos materiais do Módulo 07.

## Valores de gameplay
- h (W/(m²·K)): sem contato 0; ar parado 10; ar forçado 60; água parada 500; água corrente 2500.
- Emissividade: metal polido 0,10; metal oxidado 0,80; fosco (pedra, madeira, tijolo) 0,90; `NON_RADIATING` 0.

São valores representativos dentro das ordens de grandeza usuais, escritos sem conferência contra uma fonte citável. h não depende da velocidade nem da diferença de temperatura.

## Troca com o ambiente (`SurfaceExchange`)
Com isolamento, a temperatura da face externa T_s é a que equilibra G_iso·(T − T_s) = h·A·(T_s − T_amb) + ε·σ·A·(T_s⁴ − T_amb⁴), por Newton.

## Rede térmica (`ThermalNetwork`)
C_i·dT_i/dt = P_i − Σ G_ij·(T_i − T_j) − Q_i(T_i)

- **Corpos**: capacidade, troca com o ambiente, ambiente próprio e potência de calor.
- **Reservatórios**: temperatura fixa (lava, água corrente). Não unem agrupamentos.
- **Integração**: Euler implícito, com subdivisão adaptativa (diferença ≤ 0,05 K entre um passo e dois meios passos, até 2¹⁰ partes) e extrapolação de Richardson. A extrapolação é descartada se sair da faixa física. Corpo único sem radiação usa a solução exata do Módulo 21.
- **Energia**: fornecida − perdida = armazenada (`suppliedJoules`, `lostJoules`).
- **Custo**: uma mudança remonta só o agrupamento afetado. A até 0,01 K do regime, o agrupamento adormece e deixa de ser calculado até algo mudar.
- **Limiares**: `advance` devolve `ThermalEvent`. Em agrupamentos acoplados o instante é interpolado dentro do passo.

## Qual sistema usar
- `ThermalSystem` (Módulo 21): corpo sozinho com troca linear; leitura exata a qualquer momento.
- `ThermalNetwork`: contato entre corpos, radiação, isolamento ou refrigeração. Chamar `advance` uma vez por intervalo, por exemplo a cada 20 ticks.

## Reorganização
`SpdSolver` saiu de `electrical` para `physics.math`, porque a matriz térmica tem a mesma forma da elétrica. O algoritmo não mudou.

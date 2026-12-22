# Temperatura (Módulo 21)

## Modelo de um corpo
C·dT/dt = P − h·(T − T_amb), com C (J/K) a capacidade térmica, h (W/K) a condutância para o ambiente e P a potência de calor. Solução **exata** para P e T_amb constantes:

T(t) = T_∞ + (T₀ − T_∞)·e^(−h·t/C), T_∞ = T_amb + P/h; se h = 0, T(t) = T₀ + P·t/C.

C pode vir do material do Módulo 07: C = ρ·V·c (`ThermalSpec.of`).

## Atualização eficiente
`ThermalSystem` não atualiza nada por tick. Cada corpo guarda a temperatura do último momento em que algo mudou; ler a temperatura calcula a solução exata no instante atual. Os cruzamentos de limiares (alerta, máxima) são agendados numa fila de prioridade, e `advanceTo(tempo)` só toca os eventos vencidos. Mudar potência, ambiente, capacidade ou injetar calor instantâneo materializa a temperatura e reagenda; eventos antigos são descartados e a fila é compactada quando cresce.

## Equilíbrio e estados
- Contato entre corpos isolados: T_eq = ΣC·T / ΣC (conserva energia).
- `ThermalStatus`: NORMAL, HOT (≥ 80 % da máxima operacional do material, em K) e OVERHEATED (acima da máxima).

## Persistência
`ThermalSnapshot` (temperatura e instante). Ao restaurar, o corpo apenas relaxa para o ambiente pelo tempo descarregado, sem fonte de calor. `ThermalSnapshotNbt` grava em NBT para `PersistentBlockEntity`.

## Escopo
Troca de calor entre corpos (condução, convecção, radiação, isolamento): ver `docs/modulo-22-transferencia-calor.md`.

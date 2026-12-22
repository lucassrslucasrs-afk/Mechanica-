# Relatório — Módulo 21 (Sistema de temperatura) — início da Etapa 05

## Entregue
`ThermalSpec`, `ThermalMath`, `ThermalSystem`, `ThermalEvent`, `ThermalStatus`, `ThermalSnapshot`, `ThermalSnapshotNbt` em `com.mechanica.thermal`. Modelo: `docs/modulo-21-temperatura.md`.

## Verificado (executado)
- `javac 21 -Xlint:all` sem avisos; 248 testes (Módulos 01–21) com shim mínimo de JUnit: 248/248. Novos (15): solução exata contra a forma fechada; concordância com RK4 e composição de passos; balanço de energia (C·ΔT = ∫(P − h·ΔT)dt); tempo para atingir uma temperatura e casos inalcançáveis; equilíbrio conserva energia; capacidade a partir do material; leitura sem atualizações e evento no instante exato; mudança de entradas reagenda e descarta eventos antigos; mudança de ambiente; calor instantâneo cruza limiares; ordem cronológica; corpos removidos; 20 000 corpos parados por 20 000 ticks sem nenhum recálculo (< 500 ms); 100 000 mudanças de potência não fazem a fila crescer sem limite; restauração após tempo descarregado e validação; entradas inválidas.
- Problema meu achado em revisão antes da entrega: os eventos obsoletos ficavam na fila até vencer, o que vazaria memória em máquinas cuja potência muda a cada tick. Adicionei a compactação e o teste.

## NÃO verificado
- `ThermalSnapshotNbt` (usa CompoundTag) não foi compilado; nenhum bloco usa o sistema.
- A integração com o ambiente real do mundo (bioma, altitude) e com `ServerSettings.ambientTemperatureKelvin` não foi feita; o ambiente é um parâmetro.
- Os módulos que dependem do NeoForge (01–06 e partes de 08–10) seguem sem build real.

## Limitações
- Um corpo tem temperatura uniforme (modelo concentrado); sem gradiente interno nem mudança de fase.
- Potência e ambiente constantes entre mudanças; fontes que variam com a temperatura (realimentação) precisam reagendar.
- Calor não negativo na potência contínua; retirar calor só por `addHeat` ou pela condutância (Módulo 22).
- Baterias (Módulo 19) mantêm seu modelo térmico próprio; unificá-las com este sistema é trabalho futuro.

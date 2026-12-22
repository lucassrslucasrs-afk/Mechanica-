# Relatório — Módulo 10 (Desgaste e manutenção) — fecha a Etapa 02, exceto o Módulo 08

## Entregue
`ComponentCondition` (Novo/Bom/Desgastado/Crítico/Inoperante), `WearState` (persistente e validado), `WearProfile`, `WearInputs`, `WearModel` (taxa, avanço, estimativa de vida restante, eficiência, reparo, substituição), `WearStateNbt` (persistência NBT). Modelo e fórmulas: `docs/modulo-10-desgaste.md`.
Integra os Módulos 03 (dificuldade), 07 (resistência ao desgaste) e 09 (estado estrutural e fadiga).

## Verificado (executado)
- `javac 21 -Xlint:all` na parte sem Minecraft: sem avisos.
- 68 testes (Módulos 01–10) com shim mínimo de JUnit: 68/68. Novos (12): vida de projeto consumida exatamente em condições nominais (3600 passos), sem carga ou movimento = sem desgaste e sem contar como operação, linearidade em carga e velocidade, fatores de atrito, qualidade, material, estrutural e dificuldade, âncoras e monotonicidade do fator de temperatura, limiares de condição monotônicos, fadiga não reparável e saturada, reparo, eficiência monotônica, vida restante consistente com o avanço, validação de dados lidos e entradas inválidas.

## NÃO verificado
- `WearStateNbt` (usa CompoundTag): não compilado. Módulos 01–06 que dependem de NeoForge continuam sem build real.
- Nenhum componente usa o modelo ainda; as vidas de projeto por componente serão definidas no Módulo 08.
- Coeficientes (fatores, limiares, eficiência) são gameplay, sem calibração em jogo.

## Limitações
- Sem desgaste por tempo parado (corrosão/envelhecimento): decisão para não exigir manutenção arbitrária.
- Taxa constante dentro de cada passo (Euler explícito); passos longos com condições muito variáveis perdem precisão.
- Lubrificação é só um parâmetro (não há item/mecânica de lubrificante).
- O Módulo 08 (componentes industriais) segue pendente: é ele que liga tipos de componente, perfis de desgaste, seções e modos de falha.

# Relatório — Módulo 23 (Combustão e fontes térmicas)

## Entregue
`FuelKind`, `FuelSpec`, `FuelSupply`, `CombustionMath`, `FireboxSpec`, `FireboxControl`, `FireboxStatus`, `FireboxState`, `FireboxStateNbt`, `CombustionStep`, `Firebox`, `VanillaFuels`. Modelo: `docs/modulo-23-combustao.md`. Em código anterior: `ThermalNetwork.heatCapacity` (leitura).

Dependências: Módulos 04 (validação), 21 e 22.

## Verificado (executado)
- `javac --release 21 -Xlint:all` sem avisos no código sem NeoForge e sem JOML.
- 265 testes com shim mínimo de JUnit: 265/265 (14 novos): proporção dos combustíveis e duração vanilla; chama por razão de ar e combustível; rendimento; fumaça; combustível preservado com ar ou alimentação fechados; taxa de consumo; independência do tamanho do passo; corpo nunca acima da chama; corte exato e histerese; lava; 50 operações aleatórias com energia e combustível fechados; limite de itens por passo; aquecimento de um corpo na `ThermalNetwork` até o equilíbrio; persistência e dados corrompidos; entradas inválidas.
- `VanillaFuels` e `FireboxStateNbt`: só sintaxe e tipos, contra stubs escritos de memória. Isso não valida a API real.

## NÃO verificado
- Build real com NeoForge, pendente desde o Módulo 01; em especial `ItemStack.getBurnTime`, `hasCraftingRemainingItem` e `getCraftingRemainingItem`.
- 24 testes anteriores que usam JOML não rodaram nesta sessão (código não alterado).
- Nenhum bloco de fornalha existe; os tempos de queima da documentação foram escritos de memória, mas em jogo são lidos do próprio Minecraft.

## Limitações
- Sem umidade, cinza, dissociação nem tempo de ignição; a chama calculada é mais quente que a real.
- Dentro do passo, só a fornalha altera o corpo; usar passos curtos perante a constante de tempo dele.
- Fumaça é só energia perdida; ainda não há efeito visual ou no ambiente.
- Pilha de itens que devolvem recipiente é recusada, para não perder o recipiente.

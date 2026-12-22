# Transformadores e proteção (Módulo 20)

## Transformador (`TransformerSpec`, `TransformerLink`)
Conversor CC-CC com relação de tensão n = V_secundário/V_primário (>1 eleva, <1 reduz).
- Perdas: P_perda = P_núcleo + c·P_saída². O núcleo perde sempre que energizado; o cobre perde com o quadrado da saída; c é calculado para que a eficiência na potência nominal seja a especificada. Logo **P_entrada = P_saída + P_núcleo + c·P_saída²**: sem carga o primário ainda consome as perdas do núcleo, e a eficiência máxima ocorre em carga parcial. Nunca há mais saída que entrada.
- Acoplamento à rede (`TransformerLink`): os terminais são dois nós DEDICADOS em agrupamentos diferentes. O secundário é uma fonte com EMF n·V_primário e o primário é uma carga de potência constante igual à entrada exigida. Relaxação com amortecimento; `ElectricalCoupling.solve` varre os transformadores (também em cadeia) até convergir. Fluxo unidirecional (primário → secundário).
- Estados: DEENERGIZED (primário sem tensão), OK, OVERLOAD (acima da nominal, aquece), TRIPPED (acima de `tripFactor` × nominal: desliga e só volta com `reset()`).

## Proteção
- `ThermalElement`: curva de tempo inverso I²t. Acumula w += (I² − I_nom²)·dt acima da nominal e relaxa exponencialmente abaixo dela; dispara em w ≥ W. Com corrente constante a frio, t = W/(I² − I_nom²).
- `Fuse`: só o elemento térmico; de uso único (queimado só volta com `replace()`). Um curto o funde em milissegundos.
- `CircuitBreaker`: elemento térmico mais disparo **magnético instantâneo** em |I| ≥ múltiplo × nominal (curto); rearmável.
- `ProtectedGrid`: envolve a `ElectricalNetwork`. A cada tick resolve, lê as correntes de TODOS os cabos protegidos, atualiza os dispositivos, abre os cabos dos que atuaram e re-resolve; atuações instantâneas em cascata no mesmo tick são tratadas até estabilizar. Dispositivo com corrente nominal acima da corrente máxima do cabo é rejeitado (não protegeria o cabo).
- Curto-circuito simplificado e controlado: uma carga resistiva de 1 mΩ. A corrente fica limitada pela fonte e pelos cabos (E/R_série), o disjuntor abre em um tick, o trecho a jusante fica DEAD e a fonte a vazio.
- Seletividade: o disjuntor a jusante (menor limiar magnético) abre sozinho numa falha moderada; num curto franco todos os que o veem acima do limiar abrem (sem seletividade).

# Redes elétricas (Módulo 17)

## Modelo
Corrente contínua, regime permanente. Nós (junções com fonte e/ou carga opcionais) ligados por cabos com **resistência total** (ida e volta, condutor único com retorno por terra comum) e **corrente máxima**. Cabos podem ser abertos (interruptor).

- **Fonte**: equivalente de Norton do `SourceModel` do Módulo 16 (E, r). Resistência interna efetiva mínima 1 µΩ (fonte ideal tornaria o sistema singular).
- **Cabo**: `CableSpec(R, I_máx)` ou `CableSpec.of(comprimento, seção, condutividade, I_máx)` com a condutividade do material (Módulo 07).
- **Carga**: resistiva (R constante) ou de potência constante (máquinas).

## Solução por agrupamento (cabos fechados)
1. Análise nodal: **G V = I**, com G a matriz de condutâncias aterrada pelas fontes e cargas resistivas (simétrica positiva definida). Até 128 nós por agrupamento usa Cholesky denso fatorado uma vez; acima disso, gradiente conjugado com pré-condicionador de Jacobi. Malhas (circuitos fechados) são resolvidas corretamente.
2. Cargas de potência constante: correntes λ·P/V resolvidas por ponto fixo, reaproveitando a fatoração.
3. **Colapso (brownout)**: se a demanda excede o que a rede entrega, uma bisseção encontra a maior fração λ atendível, igual para todas as cargas de potência constante; status BROWNOUT.
4. Sem fonte: DEAD (tensões nulas; demanda informada).
5. Por nó: tensão, corrente e potência da fonte, corrente e potência servida e demandada da carga. Por cabo: corrente (positiva de a para b), perda I²R, fração da corrente máxima e flag de sobrecarga. Por agrupamento (`ClusterReport`): gerado, servido, demandado, perdas nos cabos e nas fontes, fração atendida, eficiência.
6. **Conservação**: gerado = servido + perdas nos cabos + perdas internas das fontes (testado em malhas com brownout); Kirchhoff nas junções.

## Atualização sem recalcular tudo
Mesmo esquema da rede mecânica: mudanças estruturais (nó, cabo, interruptor) incrementam `topologyVersion` e marcam só os nós afetados; `solve()` recalcula apenas os agrupamentos que os contêm e os demais mantêm o resultado em cache (testado: mesmo objeto). Mudar fonte ou carga não altera a topologia.

## Escopo
Proteções (fusíveis, disjuntores) e transformadores: Módulo 20. Geradores: 18. Baterias: 19. Esta rede só sinaliza a sobrecarga do cabo.

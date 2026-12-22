# Relatório — Módulo 20 (Transformadores e proteção) — fecha a Etapa 04

## Entregue
`TransformerSpec`, `TransformerLink`, `TransformerStatus`, `ElectricalCoupling`; `ProtectiveDevice`, `Fuse`, `CircuitBreaker`, `ThermalElement`, `ProtectedGrid`, `TripEvent`. Modelo: `docs/modulo-20-transformadores-protecao.md`.

## Verificado (executado)
- `javac 21 -Xlint:all` sem avisos; 233 testes (Módulos 01–20) com shim mínimo de JUnit: 233/233. Novos (21):
  - fusível e disjuntor: corrente nominal nunca dispara; tempo de disparo contra W/(I² − I_nom²) para 5 correntes (dentro de um passo) e monotonicamente decrescente; curto funde o fusível no primeiro tick; resfriamento dá memória térmica; disparo magnético instantâneo independente de dt; rearme do disjuntor; fusível exige troca; parâmetros inválidos;
  - rede protegida: operação normal por 400 ticks sem disparos; sobrecarga sustentada dispara termicamente no tempo previsto (2,2 s) e o lado protegido fica sem energia; curto de 1 mΩ abre em um tick, o evento é instantâneo e a rede volta ao rearmar após limpar a falha; seletividade (disjuntor a jusante isola falha moderada sem abrir o a montante); curto franco abre os dois; fusível queimado permanece aberto até `replaceFuse`; regras de proteção;
  - transformador: modelo de perdas (eficiência nominal, núcleo a vazio, pico em carga parcial); elevador com V_s = n·V_p, perdas no modelo e balanço de energia do sistema; a vazio consome só o núcleo; sem alimentação, sem saída; sobrecarga desliga e permanece desligado até o rearme; sobrecarga entre a nominal e o disparo opera com aviso; abaixador; transmissão em alta tensão (1 A, ~1 W de perda na linha contra ~127 W a 100 V) gasta menos energia na fonte, mesmo pagando as perdas dos dois transformadores, com balanço de energia fechado no sistema de três agrupamentos.
- **Falha numérica real achada e corrigida em código do Módulo 17**: a corrente das fontes era calculada como g·(E − V) e, para resistência interna minúscula (1 µΩ, g = 10⁶ S), sofria cancelamento catastrófico (erro da ordem de 10⁻⁵ W na potência). Passou a sair da lei dos nós (soma das correntes dos cabos mais a da carga). Os 211 testes anteriores continuam passando.
- Outros erros meus corrigidos: `ProtectedGrid` abria um cabo antes de ler a corrente dos demais e a rede acusava alterações pendentes (agora lê todas as correntes e só então abre); e a tolerância interna do ponto fixo foi apertada para 1e-12.

## NÃO verificado
- Nenhum bloco de transformador, fusível ou disjuntor existe; `ProtectedGrid` e `TransformerLink` funcionam sobre a `ElectricalNetwork` em memória.
- Acoplamento com outras redes (mecânica) e persistência do estado térmico dos dispositivos.
- Os módulos que dependem do NeoForge (01–06 e partes de 08–10) seguem sem build real.

## Limitações
- Transformador de fluxo unidirecional e em corrente contínua (conversor); sem inversão de fluxo nem regeneração.
- A convergência do acoplamento depende de relaxação (testada em cadeias de dois transformadores); redes malhadas com vários transformadores em laço não foram testadas.
- Elemento térmico de modelo simples (sem memória térmica entre sobrecargas além do resfriamento exponencial).
- O curto-circuito é uma carga de 1 mΩ; não há arco, explosão nem dano ao cabo.
- O estado do disjuntor não é persistido ainda.

## Estado da Etapa 04
Código dos Módulos 16 a 20 completo. Critérios de build e execução no jogo continuam pendentes junto com as Etapas 01 a 03.

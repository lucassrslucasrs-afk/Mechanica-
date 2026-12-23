# Módulo 43 — Lógica industrial

Um bloco, o **Módulo lógico**: uma placa no chão, colocada como um repetidor. Recebe redstone, decide e devolve redstone, então complementa os circuitos do jogo em vez de substituí-los.

- **Entrada**: atrás. **Lado**: o sinal mais forte entre a esquerda e a direita. **Saída**: na frente; também energiza o bloco sólido da frente.
- Cada módulo tem um tick de atraso.

## Uso
| Ação | Resultado |
|---|---|
| Mão vazia | mostra função, ajuste e sinais |
| Agachado, mão vazia | próxima função, com explicação |
| Pó de redstone / tocha de redstone | aumenta / diminui o ajuste (não gasta) |

## Funções
| Função | O que faz | Ajuste |
|---|---|---|
| E, OU, Só uma | condições com as duas entradas | – |
| A partir de, Abaixo de | comparam a entrada com o nível | nível |
| Limite | repassa a entrada, sem passar do nível | nível |
| Atraso para ligar, Atraso para desligar, Pulso | temporização; o lado zera | tempo |
| Memória | a entrada liga, o lado desliga; com as duas, desliga | – |
| Sequência | cada pulso sobe um nível; depois do último volta a 0; o lado zera | último nível |
| Intertravamento | só passa com o lado ligado; se o lado cair, é preciso desligar e religar a entrada | – |

Nas comparações e no limite, um sinal no lado substitui o nível ajustado. Tempos: 0,5; 1; 2; 3; 5; 10; 15; 20; 30; 45 s; 1; 2; 3; 5; 10 min.

## Exemplos
- **Partida sem carga**: sensor de rotação no motor (liga acima de 200 RPM) → *Memória* → tocha de redstone → embreagem. O eixo só engata depois que o motor embala. (A embreagem solta com sinal, por isso a tocha.)
- **Parada de segurança**: alavanca na entrada, sensor de temperatura em "liga abaixo" no lado → *Intertravamento* → acionador do motor. Se esquentar, para e não religa sozinho.
- **Troca de marcha**: botão → *Sequência* → variador.

## Arquitetura
- `automation.logic` (Java puro): `LogicFunction` e `LogicModule`, que avança um tick por vez e tem a memória exposta para salvar.
- `automation.minecraft`: `LogicModuleBlock(Entity)`.
- Funções, ajuste e memória são salvos: um temporizador continua de onde parou.

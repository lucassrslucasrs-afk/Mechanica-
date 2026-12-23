# Limitações conhecidas

## Antes de tudo
**O mod não está completo.** O código nunca foi compilado com o NeoForge real por quem o escreveu. As partes ligadas ao Minecraft só foram conferidas contra versões simplificadas das classes do jogo. Espere erros na primeira compilação.

## Anunciado no plano e ainda não disponível ao jogador
- Eletricidade, vapor, tubulações e redes de calor: só o cálculo existe.
- Peças de veículo: só invisíveis, por comando, e não são salvas.
- Montar estruturas móveis exige comando de administrador.
- Animações de eixos, engrenagens, hélices, pistões e turbinas (Parte IV do plano). Só os itens nas esteiras se movem.
- Sons próprios.

## Jogando
- Sem JEI nem EMI; use `/mechanica recipe`.
- No modo Pacífico não há varas de blaze, então não há motor grande.
- A montadora tem 23 opções trocadas uma a uma; clicar com a peça pronta escolhe direto.
- Areia no moedor pequeno é lenta.
- As mensagens dos blocos usam sempre Celsius.

## Multijogador
- Funis e carregadores de outra pessoa ignoram as permissões.
- Veículos não têm dono.
- Quem anda sobre uma estrutura rápida pode sentir solavancos e parecer tremer para os outros.

## Dados e desempenho
- Remover o mod apaga os blocos dele, e também os blocos do jogo que estiverem em estruturas montadas.
- Queda do servidor entre salvar dois chunks vizinhos pode perder ou repetir um item em trânsito, como com funis.
- Veículos com milhares de blocos à vista podem baixar os quadros por segundo.

As limitações de cada sistema estão nos relatórios `docs/modulo-NN-relatorio.md`.

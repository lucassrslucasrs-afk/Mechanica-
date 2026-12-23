# Núcleo de física e cola forte

Cole blocos num **núcleo de física**, ative-o, e tudo que está colado vira um corpo só: cai, bate, tomba e rola, com o peso dos blocos.

## Como usar
1. Ponha o núcleo encostado na construção.
2. Com a **cola forte** na mão, clique em dois cantos. Tudo que se encosta dentro dessa caixa fica colado, até 24 blocos de lado. Linhas verdes mostram o que está colado.
3. Clique no núcleo com a mão vazia, ou dê um sinal de **redstone**. Só vai junto o que está colado.
4. Clique no núcleo solto para devolver os blocos ao mundo, no encaixe mais próximo. Se ele tombou, o primeiro clique o põe de pé.

- Agachado com a cola: cancela a marcação ou solta o bloco clicado.
- Agachado no núcleo, com a mão vazia: mostra quantos blocos iriam e o peso.
- Terra e pedra naturais também podem ser coladas. Tochas e alavancas acompanham o bloco em que estão presas.
- Baús levam o que têm dentro, mas só abrem depois de presos de novo.
- A cola continua nos blocos depois de voltar. Quebrar um bloco tira a cola dele.

Com assento, painel e peças de veículo colados, o conjunto também pode ser pilotado: veja [veículos](veiculos.md).

## Receitas
- **Núcleo:** 4 chapas de ferro nos cantos, 2 engrenagens de ferro em cima e embaixo, 2 redstones dos lados e uma bola de slime no meio.
- **Cola forte:** 2 bolas de slime e 1 chapa de ferro. Dura 128 usos.

No código: `GlueMap` guarda a cola, sem Minecraft; `StrongGlueItem` a aplica; `CoreAssembly` solta e prende; `StructureManager` cuida do corpo.

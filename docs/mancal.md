# Mancal giratório

Um bloco que **gira o que estiver colado na frente dele**, movido por um eixo. Serve para portas, moinhos, pontes levadiças, portões e guindastes do seu jeito.

## Como usar
1. Ponha o mancal. O **prato de madeira** é a frente, e o eixo entra por **trás**.
2. Construa na frente do prato e junte os blocos com **cola forte**. O bloco encostado no prato é o centro do giro.
3. Ligue um motor ao eixo. Valem engrenagens, polias, cardã, Eixo de Curva, inversor e embreagem.
4. Clique no mancal com a mão vazia: ele prende o que está colado e gira junto com o eixo.
5. Clique de novo: a estrutura volta sozinha até encaixar e vira blocos outra vez.

- **Agachado**, sem nada preso: escolhe até onde gira: sem parar, um quarto de volta ou meia volta. Agachado com algo preso: mostra peso e rotação.
- Com um quarto ou meia volta, ela para no fim e também na posição inicial. Para fechar, dê um sinal de **redstone** no mancal: ele inverte o sentido. Uma alavanca encostada abre e fecha a porta.
- **Eixo parado, estrutura firme:** ela não cai nem volta sozinha.
- Baús levam o que têm dentro, mas só abrem depois de virar blocos.
- Quem está em cima vai junto, e o que está no caminho é empurrado.

## Força
Dentro do mancal há uma rosca sem-fim: **40 voltas do eixo dão 1 volta da estrutura**. Um motor a combustível sozinho dá cerca de uma volta a cada 9 segundos. Engrenagens mudam isso.

Deitado (porta), o peso quase não atrapalha. Em pé (moinho, ponte), o motor ergue o que estiver de um lado só. Se mostrar "carga pesada demais":

- ponha **contrapeso** do outro lado do centro; ou
- reduza a velocidade com engrenagens, para ganhar força.

## Limites
- Em pé, só vira blocos de novo na posição em que foi montada, porque os blocos do jogo não ficam de cabeça para baixo. Deitada, encaixa em qualquer quarto de volta.
- Se bater em um bloco do mundo ela para, sem quebrar nada, e pode voltar. O eixo continua girando: há uma embreagem dentro.
- Quebrar o mancal devolve os blocos no encaixe mais próximo. Se o lugar estiver ocupado, a estrutura fica solta no mundo.
- Peças de eixo e máquinas que giram junto ficam paradas, e um painel de comando preso não pilota.
- O vento não gira o moinho: ele é movido pelo eixo.
- Num veículo o mancal vai como peça parada.

**Receita (montadora):** 2 rolamentos, 1 engrenagem de aço, 2 chapas de aço e 1 eixo.

No código: `Hinge`, `Swing` e `WormGear` fazem as contas, sem Minecraft; `MountedBody` leva o corpo a cada tick; `StructureManager` guarda o ângulo com a estrutura. O [pistão](pistao.md) usa a mesma base.

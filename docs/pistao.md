# Pistão de rosca

Um bloco que **empurra e puxa o que estiver colado na frente dele**, movido por um eixo. Serve para elevadores, portões de correr, passagens secretas e prensas do seu jeito.

## Como usar
1. Ponha o pistão. A **cabeça de aço e madeira** é a frente, e o eixo entra por **trás**.
2. Construa na frente e junte os blocos com **cola forte**.
3. Ligue um motor ao eixo.
4. Clique no pistão com a mão vazia: ele prende o que está colado. O primeiro sentido em que o eixo girar **estica**; o contrário **recolhe**.
5. Para voltar, dê um sinal de **redstone** no pistão, que inverte o sentido. Uma alavanca encostada nele sobe e desce o elevador.
6. Clique de novo: a estrutura anda até o bloco mais próximo e vira blocos ali mesmo, com a haste esticada. Outro clique a prende de novo.

- **Agachado**, sem nada preso: muda o alcance, de 1 a 8 blocos (começa em 4). Com algo preso: mostra peso e velocidade.
- **Eixo parado, estrutura firme:** a rosca segura o peso.
- Quem está em cima vai junto, e o que está no caminho é empurrado.
- Clicar com a haste esticada e nada na ponta recolhe a haste.

## Força
**5 voltas do eixo avançam 1 bloco.** Um motor a combustível sozinho anda quase 1 bloco por segundo. Para erguer mais peso, reduza a velocidade com engrenagens. De lado ou para baixo, o peso quase não atrapalha.

## Limites
- Se bater em um bloco do mundo ele para, sem quebrar nada, e pode voltar.
- Quebrar o pistão devolve os blocos no lugar mais próximo. Se estiver ocupado, a estrutura fica solta no mundo.
- A haste é só desenho: não segura nem empurra ninguém. Só a estrutura faz isso.
- Um pistão fica preso no mundo: não funciona dentro de um veículo nem em cima de outro pistão.

**Receita (montadora):** 2 hastes de aço, 1 rolamento, 2 chapas de aço e 1 eixo.

No código: `Slide` faz as contas, sem Minecraft; `MountedBody` e `MountBlockEntity` são os mesmos do [mancal](mancal.md); `ScrewPistonRenderer` desenha a haste.

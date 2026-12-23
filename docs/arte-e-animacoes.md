# Arte e animações

## Desenhos
Texturas e modelos saem de `tools/art` (Python com Pillow e NumPy). Não edite os arquivos de `textures/block` e `models/block` à mão: o gerador apaga e refaz as duas pastas.

- `kit.py`: paletas de cinco tons, painéis, tábuas, tijolos, caixas e rodas.
- `blocks.py`, `blocks2.py`: cada bloco, com o corpo parado e as peças que se movem.
- `build.py`: grava tudo. `python3 tools/art/build.py`
- `sheet.py`: folha com todos os blocos, sem abrir o jogo. `python3 tools/art/sheet.py folha.png`

Regras: 16×16, sem suavização, cinco tons por material, uma cor ou forma dominante por bloco.

## Movimento
1. `LevelMotion`, no servidor, olha a rotação de cada bloco a cada 4 ticks e só avisa quando ela muda mais de 5%, liga ou para.
2. `ClientMotion`, no cliente, guarda o último aviso; `Spin` calcula o ângulo de cada quadro.
3. `MovingParts` diz quais peças cada bloco tem e como se mexem.
4. `PartDrawer` desenha.

Uma peça segue o **eixo** (gira quando ele gira), o **trabalho** (só com a máquina produzindo) ou a **saída** (embreagem e variador).

Para acrescentar uma peça: `part(...)` em `tools/art`, o nome dela em `PARTS_OF` (desenho do item) e uma linha em `MovingParts`. Um teste confere se as duas listas batem.

## Vitrine
O fluxo `vitrine` do GitHub abre o jogo, monta uma cena e tira fotos. Roda à mão ou num envio com `[vitrine]` na mensagem. O código fica em `src/showcase` e não vai no JAR.

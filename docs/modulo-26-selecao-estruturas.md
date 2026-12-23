# Detecção e seleção de estruturas (Módulo 26)

`com.mechanica.structures.selection` decide os blocos, sem depender do Minecraft. `com.mechanica.structures.minecraft` lê o mundo.

## Quem se move junto
A partir de um bloco inicial, a busca segue estas ligações entre vizinhos, nesta ordem:

1. **Metades** (porta, cama, baú duplo, pistão estendido) e **cola** (`Bond`): sempre juntos.
2. **Terreno**: só entra com cola.
3. **Apoiados** (tocha, alavanca, escada de mão): acompanham só o bloco em que se apoiam.
4. **Modo**:
   - `FRAME` (padrão): só o chassi une os blocos encostados nele.
   - `CONNECTED`: tudo que se encosta.

A relação é simétrica: qualquer bloco da estrutura serve de início e dá o mesmo resultado.

## Para não levar a casa junto
- No modo `FRAME`, uma construção encostada perde no máximo a camada que toca o chassi.
- Exclusão de blocos e região delimitada.
- Aviso com a quantidade de vizinhos que ficam para trás.
- Limites de blocos, massa e tamanho. Ao passar do limite de blocos ou de tamanho a busca para, e nada incompleto é considerado válido.
- `sameBlocksAs`: a montagem refaz a seleção e compara com a prévia aprovada.

## Problemas (`SelectionIssue`)
- **Impedem a montagem**: INVALID_SEED, TOO_MANY_BLOCKS, TOO_HEAVY, TOO_LARGE, UNLOADED, HELD_BY_IMMOVABLE, SPLIT_BLOCK, MISSING_ROLE.
- **Avisos**: LEAVES_NEIGHBORS, LOSES_SUPPORT, LOSES_WATER.

Cada um tem texto em pt_br e en_us.

## Tags de bloco (`data/mechanica/tags/block/structure/`)
| Tag | Uso | Conteúdo inicial |
|---|---|---|
| `frame` | chassi | slime e mel, até existir o chassi do Mechanica |
| `terrain` | terreno natural | terra, areia, cascalho, argila, pedras naturais, end stone |
| `immovable` | nunca se move | bedrock, portais, spawners, deepslate reforçado |
| `joint` | fica no mundo | vazia |
| `controller` | assento ou painel | `minecraft:lectern` (provisório, M35) |

Bloco inquebrável também é tratado como imóvel. Pedra natural conta como terreno mesmo quando usada em construção; colar resolve.

## Limites (`mechanica-server.toml`, seção `structures`)
`maxBlocks` 2048, `maxMassTonnes` 10000, `maxExtentBlocks` 64. São valores de gameplay.

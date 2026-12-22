# Montagem e desmontagem (Módulo 27)

`com.mechanica.structures.assembly` tem a lógica, sem depender do Minecraft. `structures.minecraft` edita o mundo e salva.

## Regra central
A qualquer momento, inclusive depois de um erro, cada bloco existe em exatamente um lugar: no mundo ou em uma `AssembledStructure`.

## Montar (`StructureAssembler.assemble`)
1. Refaz a seleção e compara com a prévia aprovada. Se mudou, devolve `CHANGED` e nada acontece.
2. Copia todos os blocos e seus dados antes de mexer em qualquer um.
3. Retira os blocos, começando pelos apoiados (tochas).
4. Avisa os vizinhos uma única vez, no fim.

Se algo falhar, recoloca tudo (`ROLLED_BACK`). Se um bloco não puder voltar, ele fica numa estrutura menor, devolvida em `PARTIAL`, que deve ser guardada.

## Desmontar (`StructureAssembler.disassemble`)
- Posição de destino e giro em múltiplos de 90° no eixo vertical, os únicos que se encaixam na grade.
- Verifica todas as posições antes. Uma ocupada ou fora do mundo recusa a operação inteira, com a lista das posições.
- Ar, água e plantas substituíveis são substituídos.
- Depois de desmontada, a estrutura fica inutilizável: não há como colocar os mesmos blocos duas vezes.

Quando há erro ao recolocar ou retirar um bloco, a decisão não vem da exceção e sim do que está de fato no mundo.

## No Minecraft (`LevelStructureWorld`)
- O conteúdo é copiado; depois o original é esvaziado e sua block entity retirada, antes do bloco. Assim nada cai no chão e quem estiver com o baú aberto não pega itens do original.
- Blocos são trocados sem avisar vizinhos, sem recalcular formas e sem soltar itens.
- A água de blocos alagados fica no lugar. Ao desmontar, o bloco se alaga se houver água no destino.

## Salvamento (`StructureNbt`)
Versionado pela cadeia de migração do Módulo 04. Um bloco desconhecido recusa a leitura inteira; quem chama deve guardar o NBT original, em vez de deixar o bloco sumir.

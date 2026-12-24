package com.mechanica.structures.recovery;

import com.mechanica.structures.assembly.AssembledStructure;
import com.mechanica.structures.assembly.StructureWorld;
import com.mechanica.structures.selection.GridPos;
import java.util.Optional;
import java.util.TreeMap;

/**
 * Ao carregar um registro com troca pendente, compara com o mundo salvo e deixa cada bloco em um lugar so:
 *
 * <ul>
 *   <li>retirado do mundo, mas o mundo salvo ainda o tem: fica com o mundo;</li>
 *   <li>colocado no mundo, mas o mundo salvo nao o tem: volta para a estrutura.</li>
 * </ul>
 *
 * <p>A decisao e por bloco, porque a estrutura pode atravessar chunks salvos em momentos diferentes.
 */
public final class StructureRecovery {
    private StructureRecovery() {}

    /**
     * @param world com os chunks da troca ja carregados
     * @return registro corrigido e sem pendencia, ou vazio se nao sobrou nenhum bloco com a estrutura
     */
    public static <B> Optional<StructureRecord<B>> recover(StructureWorld<B> world, StructureRecord<B> record) {
        StructureRecord.Pending p = record.pending();
        if (p == null) {
            return Optional.of(record);
        }
        TreeMap<GridPos, AssembledStructure.Part<B>> mine = new TreeMap<>();
        record.structure().parts().forEach((local, part) -> {
            GridPos r = p.turn().rotate(local);
            GridPos pos = new GridPos(r.x() + p.origin().x(), r.y() + p.origin().y(), r.z() + p.origin().z());
            if (!world.holds(pos, world.rotated(part.block(), p.turn()))) {
                mine.put(local, part);
            }
        });
        if (mine.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(new StructureRecord<>(
                new AssembledStructure<>(record.structure().id(), mine, record.structure().bonds()), record.state(), null, record.swing()));
    }
}

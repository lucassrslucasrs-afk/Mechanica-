package com.mechanica.structures.selection;

import com.mechanica.api.structure.IPhysicalBody;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.SortedMap;

/**
 * Resultado da selecao, para previa e para a montagem. Se {@link #valid()} for falso, os blocos servem so para mostrar
 * o problema: a lista pode estar incompleta e nunca deve ser montada.
 *
 * @param blocks blocos selecionados, em ordem deterministica
 * @param bounds caixa que os contem; nula se nao ha blocos
 */
public record StructureSelection(SortedMap<GridPos, BlockTraits> blocks, double massKg, GridBox bounds,
                                 List<SelectionIssue> issues) implements IPhysicalBody {
    public StructureSelection {
        blocks = Collections.unmodifiableSortedMap(blocks);
        issues = List.copyOf(issues);
    }

    public boolean valid() {
        return !blocks.isEmpty() && issues.stream().noneMatch(i -> i.kind().blocking());
    }

    public boolean has(SelectionIssue.Kind kind) {
        return issues.stream().anyMatch(i -> i.kind() == kind);
    }

    /** Quantos blocos ha de cada funcao. */
    public Map<StructureRole, Integer> roles() {
        Map<StructureRole, Integer> count = new EnumMap<>(StructureRole.class);
        blocks.values().forEach(t -> count.merge(t.role(), 1, Integer::sum));
        return count;
    }

    /**
     * Verdadeiro se os blocos sao exatamente os mesmos, no mesmo estado. A montagem deve refazer a selecao e comparar
     * com a previa aprovada pelo jogador: se algo mudou no intervalo, a previa ja nao vale.
     */
    public boolean sameBlocksAs(StructureSelection other) {
        return blocks.equals(other.blocks);
    }
}

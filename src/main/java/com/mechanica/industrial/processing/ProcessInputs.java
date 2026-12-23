package com.mechanica.industrial.processing;

import java.util.List;
import java.util.Optional;

/** Escolhe de quais compartimentos sai cada ingrediente. */
public final class ProcessInputs {
    /** Um compartimento de entrada. */
    public interface Slot {
        int count();

        /** @param item id de item ou tag, como em {@link ProcessDefinition.Ingredient} */
        boolean matches(String item);
    }

    private ProcessInputs() {}

    /** Quanto tirar de cada compartimento; vazio se falta algo. */
    public static Optional<int[]> plan(List<ProcessDefinition.Ingredient> ingredients, List<? extends Slot> slots) {
        int[] taken = new int[slots.size()];
        for (ProcessDefinition.Ingredient need : ingredients) {
            int missing = need.count();
            for (int i = 0; i < taken.length && missing > 0; i++) {
                int free = slots.get(i).count() - taken[i];
                if (free > 0 && slots.get(i).matches(need.item())) {
                    int used = Math.min(free, missing);
                    taken[i] += used;
                    missing -= used;
                }
            }
            if (missing > 0) {
                return Optional.empty();
            }
        }
        return Optional.of(taken);
    }
}

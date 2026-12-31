package com.mechanica.exoarmor.crafting;

import com.mechanica.exoarmor.core.ExoPiece;
import java.util.List;

/**
 * Uma fabricacao na estacao de engenharia: construir uma peca MK-I ({@code from} 0) ou evoluir uma peca de geracao. Cada
 * etapa gasta o seu material no inicio e depois a energia do eixo; so termina a ultima.
 *
 * @param piece a peca
 * @param from geracao de entrada (0: construir do zero)
 * @param to geracao que sai
 */
public record ExoBlueprint(ExoPiece piece, int from, int to, List<Stage> stages) {
    public ExoBlueprint {
        stages = List.copyOf(stages);
    }

    /** @param name nome da etapa (estrutura, chapas, mecanismos, calibracao...) */
    public record Stage(String name, List<Ingredient> inputs, double energyJoules) {
        public Stage {
            inputs = List.copyOf(inputs);
        }
    }

    public record Ingredient(String item, int count) {}

    public double totalEnergy() {
        return stages.stream().mapToDouble(Stage::energyJoules).sum();
    }

    /** O que esta errado no arquivo; vazio se esta certo. */
    public List<String> validate() {
        List<String> out = new java.util.ArrayList<>();
        if (to < 1 || to > 4 || from != (to == 1 ? 0 : to - 1)) {
            out.add("geracao " + from + " -> " + to);
        }
        if (stages.isEmpty()) {
            out.add("sem etapas");
        }
        for (Stage s : stages) {
            if (s.energyJoules() <= 0.0 || s.inputs().isEmpty()) {
                out.add("etapa " + s.name() + " sem energia ou material");
            }
            for (Ingredient i : s.inputs()) {
                if (i.count() <= 0 || !i.item().contains(":")) {
                    out.add("material " + i);
                }
            }
        }
        return out;
    }
}

package com.mechanica.structures.minecraft;

import com.mechanica.structures.selection.GridPos;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.UUID;

/**
 * Desenho de um veiculo, sem os itens nem o combustivel: a frente dele e o norte, a fileira da frente esta em z = 0, a mais baixa em
 * y = 0, e ele esta centrado em x = 0.
 *
 * @param owner quem o salvou; nulo num chassi do jogo
 * @param author nome de quem salvou
 * @param blocks os dados de cada bloco so dizem o que esta encaixado nele
 */
record VehicleProject(UUID id, String name, UUID owner, String author, SortedMap<GridPos, BlockSnapshot> blocks) {
    VehicleProject {
        if (blocks.isEmpty()) {
            throw new IllegalArgumentException("Projeto vazio: " + name);
        }
        blocks = new TreeMap<>(blocks);
    }

    boolean builtIn() {
        return owner == null;
    }

    /** Fileiras da frente para tras. */
    int length() {
        return blocks.keySet().stream().mapToInt(GridPos::z).max().orElse(0) + 1;
    }
}

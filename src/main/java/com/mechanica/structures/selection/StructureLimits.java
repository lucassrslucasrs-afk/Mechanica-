package com.mechanica.structures.selection;

import com.mechanica.config.ServerSettings;

/**
 * @param maxExtent maior dimensao, em blocos
 */
public record StructureLimits(int maxBlocks, double maxMassKg, int maxExtent) {
    public StructureLimits {
        if (maxBlocks < 1 || maxExtent < 1 || !(maxMassKg > 0.0) || !Double.isFinite(maxMassKg)) {
            throw new IllegalArgumentException("Limites de estrutura invalidos");
        }
    }

    public static StructureLimits of(ServerSettings s) {
        return new StructureLimits(s.maxStructureBlocks(), 1000.0 * s.maxStructureMassTonnes(), s.maxStructureExtentBlocks());
    }
}

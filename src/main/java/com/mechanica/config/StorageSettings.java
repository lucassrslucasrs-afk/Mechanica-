package com.mechanica.config;

/**
 * Capacidades do armazenamento. Diminuir uma capacidade nunca apaga nada: o que ja estava guardado fica, e so nao entra
 * mais ate voltar a caber.
 *
 * @param binStacks pilhas numa caixa a granel
 * @param tankBuckets baldes num reservatorio
 * @param warehouseBlocks blocos que um armazem alcanca
 */
public record StorageSettings(int binStacks, int tankBuckets, int warehouseBlocks) {
    public StorageSettings {
        check(ConfigLimits.BIN_STACKS, binStacks, "binStacks");
        check(ConfigLimits.TANK_BUCKETS, tankBuckets, "tankBuckets");
        check(ConfigLimits.WAREHOUSE_BLOCKS, warehouseBlocks, "warehouseBlocks");
    }

    private static void check(ConfigLimits.IntRange range, int value, String name) {
        if (!range.contains(value)) {
            throw new IllegalArgumentException(name + " fora da faixa: " + value);
        }
    }

    public static StorageSettings defaults() {
        return new StorageSettings(ConfigLimits.BIN_STACKS.def(), ConfigLimits.TANK_BUCKETS.def(), ConfigLimits.WAREHOUSE_BLOCKS.def());
    }
}

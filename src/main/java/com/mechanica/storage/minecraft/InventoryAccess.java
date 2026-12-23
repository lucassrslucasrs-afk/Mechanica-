package com.mechanica.storage.minecraft;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * Inventario de um lugar, pela interface padrao do NeoForge: baus, barris, funis, dispensers, droppers, fornalhas e blocos
 * de outros mods, com as regras de lado de cada um; e, sem bloco, vagonetes e barcos com bau.
 */
final class InventoryAccess {
    private InventoryAccess() {}

    /**
     * @param side face por onde se mexe
     * @param vehicles procurar tambem vagonetes e barcos; custa mais que olhar um bloco, entao nao pedir todo tick
     * @return nulo se nao ha inventario
     */
    static IItemHandler find(Level level, BlockPos pos, Direction side, boolean vehicles) {
        if (!level.isLoaded(pos)) {
            return null;
        }
        IItemHandler block = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, side);
        return block != null || !vehicles ? block : vehicle(level, pos, side);
    }

    private static IItemHandler vehicle(Level level, BlockPos pos, Direction side) {
        for (Entity entity : level.getEntitiesOfClass(Entity.class, new AABB(pos))) {
            IItemHandler handler = entity.getCapability(Capabilities.ItemHandler.ENTITY_AUTOMATION, side);
            if (handler != null) {
                return handler;
            }
        }
        return null;
    }
}

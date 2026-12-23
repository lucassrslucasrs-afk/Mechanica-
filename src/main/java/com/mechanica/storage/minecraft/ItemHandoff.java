package com.mechanica.storage.minecraft;

import com.mechanica.storage.transport.Side;
import com.mechanica.structures.selection.GridPos;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.items.IItemHandler;

/** Entrega de itens ao bloco vizinho: outro transportador, ou qualquer inventario. */
final class ItemHandoff {
    private ItemHandoff() {}

    /**
     * @param from quem entrega
     * @param toward lado do vizinho
     * @param overflow avanco que o pacote ja trazia (blocos)
     * @param vehicles aceitar vagonetes e barcos com bau
     * @return o que nao coube
     */
    static ItemStack give(Level level, BlockPos from, Direction toward, Cargo cargo, double overflow, boolean vehicles, boolean simulate) {
        ItemStack stack = cargo.stack();
        BlockPos target = from.relative(toward);
        if (!level.isLoaded(target)) {
            return stack;
        }
        if (level.getBlockEntity(target) instanceof TransportBlockEntity next) {
            return next.receive(stack, cargo.destination(), side(next.facing(), toward.getOpposite()), overflow, simulate);
        }
        if (level.getBlockEntity(target) instanceof SupplyPostBlockEntity post) {
            return post.accept(cargo, simulate);
        }
        IItemHandler handler = InventoryAccess.find(level, target, toward.getOpposite(), vehicles);
        return handler == null ? stack : insert(handler, stack, simulate);
    }

    static ItemStack insert(IItemHandler handler, ItemStack stack, boolean simulate) {
        ItemStack rest = stack;
        for (int i = 0; i < handler.getSlots() && !rest.isEmpty(); i++) {
            rest = handler.insertItem(i, rest, simulate);
        }
        return rest;
    }

    static BlockPos toBlockPos(GridPos p) {
        return new BlockPos(p.x(), p.y(), p.z());
    }

    /** Direcao do mundo vista de um bloco que anda para {@code facing}. */
    static Side side(Direction facing, Direction d) {
        if (d == Direction.UP) {
            return Side.ABOVE;
        }
        if (d == Direction.DOWN) {
            return Side.BELOW;
        }
        return d == facing ? Side.FRONT : d == facing.getOpposite() ? Side.BACK : d == facing.getClockWise() ? Side.RIGHT : Side.LEFT;
    }

    static Direction direction(Direction facing, Side s) {
        return switch (s) {
            case FRONT -> facing;
            case BACK -> facing.getOpposite();
            case RIGHT -> facing.getClockWise();
            case LEFT -> facing.getCounterClockWise();
            case ABOVE -> Direction.UP;
            case BELOW -> Direction.DOWN;
        };
    }
}

package com.mechanica.electrical.minecraft;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/** Bloco com contato eletrico. */
public interface WireEnd {
    boolean hasWireEnd(BlockState state, Direction side);

    /** Se a corrente passa por ele de um lado ao outro: cabo, ou disjuntor e fusivel fechados. */
    static boolean conducts(BlockState state) {
        return state.getBlock() instanceof ElectricCableBlock
                || (state.getBlock() instanceof CircuitBreakerBlock || state.getBlock() instanceof FuseBoxBlock) && state.getValue(InlineBlock.ENABLED);
    }

    /** Cabo, ou peca que se poe no meio dele, ligada ou nao. */
    static boolean inline(BlockState state) {
        return state.getBlock() instanceof ElectricCableBlock || state.getBlock() instanceof InlineBlock;
    }
}

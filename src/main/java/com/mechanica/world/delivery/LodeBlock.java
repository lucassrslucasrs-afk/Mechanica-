package com.mechanica.world.delivery;

import com.mechanica.structures.minecraft.FixedMass;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/** Pedaco de jazida: sai inteiro, pesado, e vira muito minerio no britador. */
public final class LodeBlock extends Block implements FixedMass {
    public LodeBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    public double massKg(BlockState state) {
        return LodeKind.MASS_KG;
    }
}

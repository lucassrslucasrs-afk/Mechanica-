package com.mechanica.industrial.minecraft;

import com.mechanica.api.network.Face;
import com.mechanica.mechanical.Friction;
import com.mechanica.mechanical.NodeSpec;
import com.mechanica.registry.ModBlockEntities;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/** Polia, com a correia ou corrente dela. */
public final class PulleyBlockEntity extends LinkedShaftBlockEntity {
    private static final NodeSpec SPEC = NodeSpec.passive().withInertia(4.0).withFriction(new Friction(1.5, 0.03));

    public PulleyBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.PULLEY.get(), pos, state);
    }

    @Override
    protected NodeSpec nodeSpec() {
        return SPEC;
    }

    @Override
    protected Set<Face> shaftEnds() {
        return AxisPartBlock.axisEnds(getBlockState());
    }
}

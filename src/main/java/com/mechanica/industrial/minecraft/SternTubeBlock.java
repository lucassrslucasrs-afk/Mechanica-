package com.mechanica.industrial.minecraft;

import com.mechanica.structures.minecraft.FixedMass;
import com.mechanica.structures.minecraft.Watertight;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/** Eixo vedado: atravessa o casco de um barco sem deixar a agua entrar. */
public final class SternTubeBlock extends AxisPartBlock implements FixedMass, Watertight {
    public static final MapCodec<SternTubeBlock> CODEC = simpleCodec(SternTubeBlock::new);

    public SternTubeBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<SternTubeBlock> codec() {
        return CODEC;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ShaftBlockEntity(pos, state);
    }

    @Override
    public double massKg(BlockState state) {
        return 25.0;
    }
}

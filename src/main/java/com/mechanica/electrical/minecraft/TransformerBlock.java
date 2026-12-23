package com.mechanica.electrical.minecraft;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/** Transformador: quadruplica a tensao ou a divide por quatro. Clicar agachado troca. */
public final class TransformerBlock extends InlineBlock {
    public static final MapCodec<TransformerBlock> CODEC = simpleCodec(TransformerBlock::new);

    public TransformerBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<TransformerBlock> codec() {
        return CODEC;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TransformerBlockEntity(pos, state);
    }
}

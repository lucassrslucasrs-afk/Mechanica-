package com.mechanica.structures.minecraft;

import com.mechanica.industrial.minecraft.ShaftPartBlock;
import com.mechanica.registry.ModBlockEntities;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Guincho: tambor movido por um eixo (por baixo ou pelos lados). Um cabo preso nele enrola quando o eixo gira num sentido e
 * solta no outro; parado, segura. O eixo sente a tracao do cabo vezes o raio do tambor.
 */
public final class WinchBlock extends ShaftPartBlock {
    public static final MapCodec<WinchBlock> CODEC = simpleCodec(WinchBlock::new);

    public WinchBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<WinchBlock> codec() {
        return CODEC;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new WinchBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, ModBlockEntities.WINCH.get(), WinchBlockEntity::serverTick);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!moved && !state.is(newState.getBlock()) && level instanceof ServerLevel server) { // montar ou desmontar move, nao solta
            AnchorBlock.loose(server, pos);
        }
        super.onRemove(state, level, pos, newState, moved);
    }
}

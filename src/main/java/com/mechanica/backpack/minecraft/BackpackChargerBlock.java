package com.mechanica.backpack.minecraft;

import com.mechanica.electrical.minecraft.WireEnd;
import com.mechanica.industrial.minecraft.OperableBlock;
import com.mechanica.registry.ModBlockEntities;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Carregador de baterias da mochila: ligue um cabo em qualquer lado. Clique com uma bateria para por (ate quatro), com a mao
 * vazia para tirar e ver a carga. Em pe em cima, carrega tambem as baterias da mochila vestida.
 */
public final class BackpackChargerBlock extends OperableBlock implements WireEnd {
    public static final MapCodec<BackpackChargerBlock> CODEC = simpleCodec(BackpackChargerBlock::new);

    public BackpackChargerBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<BackpackChargerBlock> codec() {
        return CODEC;
    }

    @Override
    public boolean hasWireEnd(BlockState state, Direction side) {
        return true;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new BackpackChargerBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, ModBlockEntities.BACKPACK_CHARGER.get(), BackpackChargerBlockEntity::serverTick);
    }
}

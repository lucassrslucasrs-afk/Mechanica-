package com.mechanica.exoarmor.crafting;

import com.mechanica.industrial.minecraft.ShaftPartBlock;
import com.mechanica.registry.ModBlockEntities;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Carregador mecanico da exoarmadura: uma plataforma ligada a um eixo do mod (por baixo ou pelos lados). Quem sobe nela com o
 * peitoral vestido tem o volante das costas carregado pela rotacao do eixo; o eixo sente o torque, como qualquer maquina.
 */
public final class ExoChargerBlock extends ShaftPartBlock {
    public static final MapCodec<ExoChargerBlock> CODEC = simpleCodec(ExoChargerBlock::new);

    public ExoChargerBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<ExoChargerBlock> codec() {
        return CODEC;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ExoChargerBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, ModBlockEntities.EXO_CHARGER.get(), ExoChargerBlockEntity::serverTick);
    }
}

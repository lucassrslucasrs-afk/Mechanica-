package com.mechanica.automation.minecraft;

import com.mechanica.registry.ModBlockEntities;
import com.mechanica.structures.minecraft.FixedMass;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/** Variador: a saida gira mais rapido ou mais devagar que a entrada. Num veiculo e a caixa de marchas, e a pesada tem mais marchas. */
public final class SpeedControllerBlock extends ShaftActuatorBlock implements FixedMass {
    public static final MapCodec<SpeedControllerBlock> CODEC = simpleCodec(p -> new SpeedControllerBlock(false, p));
    public static final MapCodec<SpeedControllerBlock> HEAVY_CODEC = simpleCodec(p -> new SpeedControllerBlock(true, p));

    private final boolean heavy;

    public SpeedControllerBlock(boolean heavy, BlockBehaviour.Properties properties) {
        super(properties);
        this.heavy = heavy;
    }

    public boolean heavy() {
        return heavy;
    }

    @Override
    public double massKg(BlockState state) {
        return heavy ? 180.0 : 60.0;
    }

    @Override
    protected MapCodec<SpeedControllerBlock> codec() {
        return heavy ? HEAVY_CODEC : CODEC;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SpeedControllerBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, ModBlockEntities.SPEED_CONTROLLER.get(), ShaftActuatorBlockEntity::serverTick);
    }
}

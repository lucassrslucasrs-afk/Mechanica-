package com.mechanica.industrial.minecraft;

import com.mechanica.registry.ModBlockEntities;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/** Saida extra do motor eletrico montado: na outra ponta do rotor, na linha dele, solta parte da forca para fora. */
public final class MotorOutputBlock extends ShaftPartBlock implements com.mechanica.structures.minecraft.FixedMass {
    public static final MapCodec<MotorOutputBlock> CODEC = simpleCodec(MotorOutputBlock::new);

    public MotorOutputBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<MotorOutputBlock> codec() {
        return CODEC;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MotorOutputBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, ModBlockEntities.MOTOR_OUTPUT.get(), MotorOutputBlockEntity::serverTick);
    }

    @Override
    public double massKg(BlockState state) {
        return 60.0;
    }
}

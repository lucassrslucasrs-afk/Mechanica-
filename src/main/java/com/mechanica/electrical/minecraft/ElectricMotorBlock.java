package com.mechanica.electrical.minecraft;

import com.mechanica.registry.ModBlockEntities;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/** Motor eletrico. Clicar agachado liga e desliga; redstone desliga. */
public final class ElectricMotorBlock extends RotaryMachineBlock {
    public static final MapCodec<ElectricMotorBlock> CODEC = simpleCodec(ElectricMotorBlock::new);

    public ElectricMotorBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<ElectricMotorBlock> codec() {
        return CODEC;
    }

    @Override
    protected boolean adjust(BlockState state, Level level, BlockPos pos, Player player) {
        if (level.getBlockEntity(pos) instanceof ElectricMotorBlockEntity motor) {
            motor.switchOn(!motor.isOn());
        }
        return false; // a mensagem comum ja diz se esta ligado
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ElectricMotorBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, ModBlockEntities.ELECTRIC_MOTOR.get(), RotaryMachineBlockEntity::serverTick);
    }
}

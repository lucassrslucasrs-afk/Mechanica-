package com.mechanica.thermal.minecraft;

import com.mechanica.industrial.minecraft.ConnectedPipeBlock;
import com.mechanica.thermal.grid.HeatSocket;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Condutor de calor: leva calor do que esta quente para o que esta frio. Clicar mostra a temperatura. */
public final class HeatConductorBlock extends ConnectedPipeBlock implements EntityBlock {
    private static final double RADIUS = 2.5;

    public HeatConductorBlock(BlockBehaviour.Properties properties) {
        super(properties, RADIUS);
    }

    @Override
    protected boolean connects(LevelAccessor level, BlockPos pos, Direction side) {
        BlockPos next = pos.relative(side);
        return level.getBlockState(next).getBlock() instanceof HeatConductorBlock || level.getBlockState(next).getBlock() instanceof ElectricHeaterBlock
                || level.getBlockEntity(next) instanceof HeatSocket;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new HeatConductorBlockEntity(pos, state);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof HeatConductorBlockEntity conductor) {
            player.displayClientMessage(Component.translatable("heat.mechanica.celsius", conductor.celsius()), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}

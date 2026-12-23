package com.mechanica.electrical.minecraft;

import com.mechanica.industrial.minecraft.ConnectedPipeBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Cabo isolado. Clicar mede tensao e corrente. */
public final class ElectricCableBlock extends ConnectedPipeBlock implements EntityBlock, WireEnd {
    private static final double RADIUS = 2.0;

    public ElectricCableBlock(BlockBehaviour.Properties properties) {
        super(properties, RADIUS);
    }

    @Override
    protected boolean connects(LevelAccessor level, BlockPos pos, Direction side) {
        BlockState neighbor = level.getBlockState(pos.relative(side));
        return neighbor.getBlock() instanceof WireEnd end && end.hasWireEnd(neighbor, side.getOpposite());
    }

    @Override
    public boolean hasWireEnd(BlockState state, Direction side) {
        return true;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ElectricCableBlockEntity(pos, state);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel server) {
            player.displayClientMessage(Meter.text(server, pos), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}

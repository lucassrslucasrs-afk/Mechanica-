package com.mechanica.fluid.minecraft;

import com.mechanica.fluid.grid.FluidVolume;
import com.mechanica.industrial.minecraft.ConnectedPipeBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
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

/** Cano de liquidos. Liga-se sozinho a canos, bombas, valvulas e tanques. Clicar mostra a vazao. */
public final class FluidPipeBlock extends ConnectedPipeBlock implements EntityBlock, PipeEnd {
    public FluidPipeBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    protected boolean connects(LevelAccessor level, BlockPos pos, Direction side) {
        return level instanceof Level world && PipePorts.connects(world, pos, side);
    }

    @Override
    public boolean hasPipeEnd(BlockState state, Direction side) {
        return true;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new FluidPipeBlockEntity(pos, state);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel server) {
            player.displayClientMessage(describe(server, pos), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** O que passa por esta peca, em mB por segundo. */
    static Component describe(ServerLevel level, BlockPos pos) {
        LevelPipes pipes = LevelPipes.get(level);
        String fluid = pipes.fluid(pos);
        return fluid == null ? Component.translatable("fluid.mechanica.pipe.empty")
                : Component.translatable("fluid.mechanica.pipe", BuiltInRegistries.FLUID.get(ResourceLocation.parse(fluid)).getFluidType().getDescription(),
                        Math.round(pipes.flow(pos) / FluidVolume.M3_PER_MB));
    }
}

package com.mechanica.industrial.minecraft;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;

/** Painel industrial: encoste num controlador de motor montado e clique para abrir a tela dele. */
public final class IndustrialPanelBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<IndustrialPanelBlock> CODEC = simpleCodec(IndustrialPanelBlock::new);

    public IndustrialPanelBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<IndustrialPanelBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    /** O controlador encostado, olhando primeiro atras do painel. */
    public static BlockPos controller(Level level, BlockPos pos, BlockState state) {
        Direction back = state.getValue(FACING).getOpposite();
        if (level.getBlockEntity(pos.relative(back)) instanceof IndustrialController) {
            return pos.relative(back);
        }
        for (Direction d : Direction.values()) {
            if (level.getBlockEntity(pos.relative(d)) instanceof IndustrialController) {
                return pos.relative(d);
            }
        }
        return null;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        BlockPos at = controller(level, pos, state);
        if (at == null) {
            player.displayClientMessage(Component.translatable("panel.mechanica.no_controller"), true);
        } else if (player instanceof ServerPlayer server && com.mechanica.world.access.AccessControl.check(player, level.getBlockEntity(at))) {
            IndustrialPanelNetwork.open(server, at, (IndustrialController) level.getBlockEntity(at));
        }
        return InteractionResult.CONSUME;
    }
}

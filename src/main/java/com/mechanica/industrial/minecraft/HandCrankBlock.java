package com.mechanica.industrial.minecraft;

import com.mechanica.registry.ModBlockEntities;
import com.mechanica.world.access.AccessControl;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.common.util.FakePlayer;

/** Manivela: gira enquanto alguem segura o clique; agachado, para o outro lado. O eixo sai por tras. */
public final class HandCrankBlock extends ShaftPartBlock {
    public static final MapCodec<HandCrankBlock> CODEC = simpleCodec(HandCrankBlock::new);
    /** Para onde o cabo aponta. */
    public static final DirectionProperty FACING = BlockStateProperties.FACING;
    /** Cansaco de cada clique; segurando, sao cinco por segundo. */
    private static final float EXHAUSTION = 0.02F;

    public HandCrankBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<HandCrankBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    /** Presa no bloco clicado. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getClickedFace());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    /** O jogo repete o clique enquanto o botao esta apertado. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof HandCrankBlockEntity crank && !(player instanceof FakePlayer) && AccessControl.check(player, crank)) {
            crank.turn(player.isShiftKeyDown());
            player.causeFoodExhaustion(EXHAUSTION);
            player.displayClientMessage(report(crank), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(FACING)) {
            case NORTH -> Block.box(4, 4, 1, 12, 12, 16);
            case SOUTH -> Block.box(4, 4, 0, 12, 12, 15);
            case WEST -> Block.box(1, 4, 4, 16, 12, 12);
            case EAST -> Block.box(0, 4, 4, 15, 12, 12);
            case DOWN -> Block.box(4, 1, 4, 12, 16, 12);
            case UP -> Block.box(4, 0, 4, 12, 15, 12);
        };
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new HandCrankBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, ModBlockEntities.HAND_CRANK.get(), HandCrankBlockEntity::serverTick);
    }
}

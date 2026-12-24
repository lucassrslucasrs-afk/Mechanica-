package com.mechanica.structures.minecraft;

import com.mechanica.industrial.minecraft.ShaftNodeBlockEntity;
import com.mechanica.industrial.minecraft.ShaftPartBlock;
import com.mechanica.registry.ModBlockEntities;
import com.mechanica.world.access.AccessControl;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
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

/**
 * Mancal giratorio: um clique prende o bloco da frente e tudo que esta colado nele, e o eixo que entra por tras os gira. Outro
 * clique os leva ate o encaixe mais proximo e devolve os blocos. Agachado, muda ate onde gira.
 */
public final class SwivelBearingBlock extends ShaftPartBlock {
    public static final MapCodec<SwivelBearingBlock> CODEC = simpleCodec(SwivelBearingBlock::new);
    /** Lado que gira. */
    public static final DirectionProperty FACING = BlockStateProperties.FACING;

    public SwivelBearingBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.UP));
    }

    @Override
    protected MapCodec<SwivelBearingBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    /** A frente fica para longe do bloco clicado, onde esta o apoio. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getClickedFace());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof SwivelBearingBlockEntity bearing) {
            if (AccessControl.check(player, bearing)) {
                player.displayClientMessage(player.isShiftKeyDown() ? bearing.changeTravel() : bearing.toggle(b -> AccessControl.allowed(player, b)), true);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected Component details(ShaftNodeBlockEntity part) {
        return part instanceof SwivelBearingBlockEntity bearing ? bearing.report() : null;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SwivelBearingBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, ModBlockEntities.SWIVEL_BEARING.get(), SwivelBearingBlockEntity::serverTick);
    }
}

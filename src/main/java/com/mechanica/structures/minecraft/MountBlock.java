package com.mechanica.structures.minecraft;

import com.mechanica.industrial.minecraft.ShaftNodeBlockEntity;
import com.mechanica.industrial.minecraft.ShaftPartBlock;
import com.mechanica.world.access.AccessControl;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Bloco que prende o que esta colado na frente dele e o move com o eixo que entra por tras. Um clique prende; outro leva ao encaixe
 * mais proximo e devolve os blocos. Agachado, muda ate onde vai.
 */
public abstract class MountBlock extends ShaftPartBlock {
    /** Lado em que a estrutura fica. */
    public static final DirectionProperty FACING = BlockStateProperties.FACING;

    protected MountBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.UP));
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
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof MountBlockEntity mount) {
            if (AccessControl.check(player, mount)) {
                player.displayClientMessage(player.isShiftKeyDown() ? mount.changeReach() : mount.toggle(b -> AccessControl.allowed(player, b)), true);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected Component details(ShaftNodeBlockEntity part) {
        return part instanceof MountBlockEntity mount ? mount.report() : null;
    }
}

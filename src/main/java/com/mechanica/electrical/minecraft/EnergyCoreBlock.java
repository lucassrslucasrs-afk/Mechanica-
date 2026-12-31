package com.mechanica.electrical.minecraft;

import com.mechanica.industrial.minecraft.ShaftNodeBlockEntity;
import com.mechanica.industrial.minecraft.ShaftPartBlock;
import com.mechanica.registry.ModBlockEntities;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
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

/**
 * Controlador do nucleo energetico montado: os blocos do nucleo encostam nele. A forca sai pelo lado de tras, num eixo, ou
 * pelos cabos quando ha transmissor. Recebe o combustivel (clique com ele ou funil). Clicar diz o que reconheceu ou o que
 * falta; agachado liga e desliga.
 */
public final class EnergyCoreBlock extends ShaftPartBlock implements WireEnd, com.mechanica.structures.minecraft.BuiltVehicleEngine, com.mechanica.structures.minecraft.FixedMass {
    public static final MapCodec<EnergyCoreBlock> CODEC = simpleCodec(EnergyCoreBlock::new);
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    public EnergyCoreBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<EnergyCoreBlock> codec() {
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

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    public boolean hasWireEnd(BlockState state, Direction side) {
        return true;
    }

    @Override
    protected net.minecraft.world.ItemInteractionResult useItemOn(net.minecraft.world.item.ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            net.minecraft.world.InteractionHand hand, net.minecraft.world.phys.BlockHitResult hit) {
        if (!EnergyCoreBlockEntity.isFuel(stack)) {
            return net.minecraft.world.ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof EnergyCoreBlockEntity core) {
            net.minecraft.world.item.ItemStack rest = core.fuel().insertItem(0, stack.copy(), false);
            if (!player.getAbilities().instabuild) {
                player.setItemInHand(hand, rest);
            }
        }
        return net.minecraft.world.ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moved) {
        if (!state.is(next.getBlock()) && level.getBlockEntity(pos) instanceof EnergyCoreBlockEntity core) {
            net.minecraft.world.Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), core.fuel().getStackInSlot(0).copy());
        }
        super.onRemove(state, level, pos, next, moved);
    }

    @Override
    protected boolean adjust(BlockState state, Level level, BlockPos pos, Player player) {
        if (level.getBlockEntity(pos) instanceof EnergyCoreBlockEntity core) {
            core.switchOn(!core.isOn());
        }
        return false;
    }

    @Override
    protected Component details(ShaftNodeBlockEntity part) {
        return part instanceof EnergyCoreBlockEntity core ? core.describe() : null;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new EnergyCoreBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, ModBlockEntities.ENERGY_CORE.get(), EnergyCoreBlockEntity::serverTick);
    }

    /** So o controlador: as pecas do motor pesam por si (kg). */
    @Override
    public double massKg(BlockState state) {
        return CONTROLLER_KG;
    }
}

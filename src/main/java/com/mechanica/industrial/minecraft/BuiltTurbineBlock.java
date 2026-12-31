package com.mechanica.industrial.minecraft;

import com.mechanica.registry.ModBlockEntities;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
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
 * Controlador de turbina ou maquina a vapor montada: encosta na ponta do rotor, na linha dele, e a forca sai pelo lado
 * oposto. Na turbina a gas recebe os galoes (clique com o galao ou funil). Clicar diz o que reconheceu ou o que falta;
 * agachado liga e desliga.
 */
public final class BuiltTurbineBlock extends ShaftPartBlock implements com.mechanica.structures.minecraft.BuiltVehicleEngine, com.mechanica.structures.minecraft.FixedMass {
    public static final MapCodec<BuiltTurbineBlock> CODEC = simpleCodec(BuiltTurbineBlock::new);
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    public BuiltTurbineBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<BuiltTurbineBlock> codec() {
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
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(stack.getItem() instanceof FuelCanisterItem)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof BuiltTurbineBlockEntity turbine) {
            ItemStack rest = turbine.fuel().insertItem(0, stack.copy(), false);
            if (!player.getAbilities().instabuild) {
                player.setItemInHand(hand, rest);
            }
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moved) {
        if (!state.is(next.getBlock()) && level.getBlockEntity(pos) instanceof BuiltTurbineBlockEntity turbine) {
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), turbine.fuel().getStackInSlot(0).copy());
        }
        super.onRemove(state, level, pos, next, moved);
    }

    @Override
    protected boolean adjust(BlockState state, Level level, BlockPos pos, Player player) {
        if (level.getBlockEntity(pos) instanceof BuiltTurbineBlockEntity turbine) {
            turbine.switchOn(!turbine.isOn());
        }
        return false;
    }

    @Override
    protected Component details(ShaftNodeBlockEntity part) {
        return part instanceof BuiltTurbineBlockEntity turbine ? turbine.describe() : null;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new BuiltTurbineBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, ModBlockEntities.BUILT_TURBINE.get(), BuiltTurbineBlockEntity::serverTick);
    }

    /** So o controlador: as pecas do motor pesam por si (kg). */
    @Override
    public double massKg(BlockState state) {
        return CONTROLLER_KG;
    }
}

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
 * Controlador do motor eletrico montado: encosta na ponta do rotor, na linha dele, e a forca sai pelo lado oposto. Recebe a
 * rede por cabos em qualquer lado. Clicar diz o motor reconhecido ou o que falta; agachado liga e desliga.
 */
public final class BuiltMotorBlock extends ShaftPartBlock implements WireEnd, com.mechanica.structures.minecraft.BuiltVehicleEngine, com.mechanica.structures.minecraft.FixedMass {
    public static final MapCodec<BuiltMotorBlock> CODEC = simpleCodec(BuiltMotorBlock::new);
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    public BuiltMotorBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<BuiltMotorBlock> codec() {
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
    protected boolean adjust(BlockState state, Level level, BlockPos pos, Player player) {
        if (level.getBlockEntity(pos) instanceof BuiltMotorBlockEntity motor) {
            motor.switchOn(!motor.isOn());
        }
        return false;
    }

    @Override
    protected Component details(ShaftNodeBlockEntity part) {
        return part instanceof BuiltMotorBlockEntity motor ? motor.describe() : null;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new BuiltMotorBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, ModBlockEntities.BUILT_MOTOR.get(), BuiltMotorBlockEntity::serverTick);
    }

    /** So o controlador: as pecas do motor pesam por si (kg). */
    @Override
    public double massKg(BlockState state) {
        return CONTROLLER_KG;
    }
}

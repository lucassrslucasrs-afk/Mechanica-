package com.mechanica.structures.minecraft;

import com.mechanica.structures.vehicle.PropellerSize;
import com.mechanica.structures.vehicle.VehicleBlock;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Helice; virada para cima, rotor. Clicar agachado com a mao vazia troca o tamanho. */
public final class PropellerBlock extends DirectionalBlock implements VehiclePart, EntityBlock {
    public static final MapCodec<PropellerBlock> CODEC = simpleCodec(PropellerBlock::new);
    /** Indice em {@link PropellerSize}. */
    public static final IntegerProperty SIZE = IntegerProperty.create("size", 0, PropellerSize.values().length - 1);
    private static final VoxelShape HUB = Block.box(4, 4, 4, 12, 12, 12);

    public PropellerBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(SIZE, 0));
    }

    public static PropellerSize size(BlockState state) {
        return PropellerSize.values()[state.getValue(SIZE)];
    }

    @Override
    protected MapCodec<PropellerBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, SIZE);
    }

    /** O cubo fica preso no bloco clicado. */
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
        if (!level.isClientSide) {
            BlockState now = player.isShiftKeyDown() ? state.cycle(SIZE) : state;
            level.setBlock(pos, now, Block.UPDATE_ALL);
            PropellerSize size = size(now);
            player.displayClientMessage(Component.translatable("vehicle.mechanica.propeller", size.diameter(), Math.round(size.maxWatts() / 1000.0)), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return HUB;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new VehiclePartBlockEntity(pos, state);
    }

    @Override
    public VehicleBlock vehicleBlock(BlockState state) {
        return VehicleBlock.propeller(LevelStructureView.toFace(state.getValue(FACING)), size(state));
    }

    @Override
    public double massKg(BlockState state) {
        return size(state).massKg();
    }
}

package com.mechanica.structures.minecraft;

import com.mechanica.electrical.minecraft.WireEnd;
import com.mechanica.structures.vehicle.EngineSize;
import com.mechanica.structures.vehicle.VehicleBlock;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;

/** Propulsor de plasma. Empurra para onde o jogador olhava ao coloca-lo; o bocal fica do outro lado, e os cabos entram nos demais. */
public final class ThrusterBlock extends DirectionalBlock implements VehiclePart, EntityBlock, WireEnd {
    /** Giro do anel com toda a forca (rad/s), so para desenhar. */
    public static final double FULL_SPIN = 40.0;

    private final EngineSize size;
    private final MapCodec<ThrusterBlock> codec;

    public ThrusterBlock(EngineSize size, BlockBehaviour.Properties properties) {
        super(properties);
        this.size = size;
        this.codec = simpleCodec(p -> new ThrusterBlock(size, p));
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.UP));
    }

    public EngineSize size() {
        return size;
    }

    @Override
    protected MapCodec<ThrusterBlock> codec() {
        return codec;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getNearestLookingDirection());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.setValue(FACING, mirror.mirror(state.getValue(FACING)));
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide) {
            player.displayClientMessage(Component.translatable("vehicle.mechanica.thruster", Math.round(size.thrust() / 1000.0), Math.round(size.watts() / 1000.0),
                    Component.translatable("vehicle.mechanica.side." + state.getValue(FACING).getSerializedName())), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public boolean hasWireEnd(BlockState state, Direction side) {
        return side != state.getValue(FACING).getOpposite();
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new VehiclePartBlockEntity(pos, state);
    }

    @Override
    public VehicleBlock vehicleBlock(BlockState state) {
        return VehicleBlock.thruster(size, LevelStructureView.toFace(state.getValue(FACING)));
    }

    @Override
    public double massKg(BlockState state) {
        return size.massKg();
    }
}

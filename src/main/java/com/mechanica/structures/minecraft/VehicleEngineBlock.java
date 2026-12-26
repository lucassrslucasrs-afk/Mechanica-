package com.mechanica.structures.minecraft;

import com.mechanica.industrial.minecraft.OperableBlock;
import com.mechanica.structures.vehicle.EngineSize;
import com.mechanica.structures.vehicle.VehicleBlock;
import com.mojang.serialization.MapCodec;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;

/** Motor de veiculo a carvao, um bloco por tamanho. Clicar com carvao abastece. */
public class VehicleEngineBlock extends OperableBlock implements VehiclePart {
    /** Frente. */
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    private final EngineSize size;
    private final MapCodec<VehicleEngineBlock> codec;

    public VehicleEngineBlock(EngineSize size, BlockBehaviour.Properties properties) {
        this(size, properties, p -> new VehicleEngineBlock(size, p));
    }

    VehicleEngineBlock(EngineSize size, BlockBehaviour.Properties properties, Function<BlockBehaviour.Properties, VehicleEngineBlock> factory) {
        super(properties);
        this.size = size;
        this.codec = simpleCodec(factory);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    EngineSize size() {
        return size;
    }

    /** Falso se ainda faltam pecas. */
    boolean complete(BlockState state) {
        return true;
    }

    /** Verdadeiro se este bloco e um motor que funciona. */
    static boolean works(BlockState state) {
        return state.getBlock() instanceof VehicleEngineBlock engine && engine.complete(state);
    }

    @Override
    protected MapCodec<VehicleEngineBlock> codec() {
        return codec;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    /** Um motor a jato engole ar pelo lado para onde o jogador olha, e empurra para la. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, size.jet() ? context.getHorizontalDirection() : context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new VehicleEngineBlockEntity(pos, state);
    }

    @Override
    public VehicleBlock vehicleBlock(BlockState state) {
        return size.jet() ? VehicleBlock.jet(size, LevelStructureView.toFace(state.getValue(FACING))) : VehicleBlock.engine(size);
    }

    @Override
    public double massKg(BlockState state) {
        return size.massKg();
    }
}

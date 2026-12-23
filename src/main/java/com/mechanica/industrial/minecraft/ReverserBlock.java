package com.mechanica.industrial.minecraft;

import com.mechanica.api.network.Face;
import com.mechanica.mechanical.grid.Transmission;
import com.mechanica.structures.minecraft.LevelStructureView;
import com.mojang.serialization.MapCodec;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Inversor: o eixo sai girando ao contrario. */
public final class ReverserBlock extends ShaftPartBlock implements Transmitter {
    public static final MapCodec<ReverserBlock> CODEC = simpleCodec(ReverserBlock::new);
    /** Lado da saida. */
    public static final DirectionProperty FACING = BlockStateProperties.FACING;
    /** Tres engrenagens conicas: a do meio inverte. */
    private static final Transmission REVERSED = new Transmission(-1.0, 0.97, true);
    private static final VoxelShape X = Block.box(0, 3, 3, 16, 13, 13);
    private static final VoxelShape Y = Block.box(3, 0, 3, 13, 16, 13);
    private static final VoxelShape Z = Block.box(3, 3, 0, 13, 13, 16);

    public ReverserBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<ReverserBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getClickedFace());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    private static Face output(BlockState state) {
        return LevelStructureView.toFace(state.getValue(FACING));
    }

    @Override
    public Set<Face> ends(BlockState state) {
        return EnumSet.of(output(state), output(state).opposite());
    }

    @Override
    public Map<Face, Transmission> transmissions(BlockState state) {
        return Map.of(output(state), REVERSED);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(FACING).getAxis()) {
            case X -> X;
            case Y -> Y;
            case Z -> Z;
        };
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TransmissionBlockEntity(pos, state);
    }
}

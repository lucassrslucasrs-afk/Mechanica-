package com.mechanica.structures.minecraft;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Lanterna: num veiculo montado, acende fraca com os farois e forte quando ele freia. */
public final class TailLightBlock extends HorizontalDirectionalBlock implements FixedMass {
    public static final MapCodec<TailLightBlock> CODEC = simpleCodec(TailLightBlock::new);
    /** Apagada, com os farois, freando. */
    public static final IntegerProperty GLOW = IntegerProperty.create("glow", 0, 2);

    public TailLightBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(GLOW, 0));
    }

    @Override
    protected MapCodec<TailLightBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, GLOW);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    /** Fica rente ao fundo do bloco: encosta no que esta atras. */
    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(FACING)) {
            case SOUTH -> Block.box(1, 4, 0, 15, 12, 5);
            case EAST -> Block.box(0, 4, 1, 5, 12, 15);
            case WEST -> Block.box(11, 4, 1, 16, 12, 15);
            default -> Block.box(1, 4, 11, 15, 12, 16);
        };
    }

    @Override
    public double massKg(BlockState state) {
        return 3.0;
    }
}

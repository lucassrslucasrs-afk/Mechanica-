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
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Radiador: encostado num motor, ou em outro radiador que encosta nele, leva o calor embora. */
public final class RadiatorBlock extends HorizontalDirectionalBlock implements FixedMass {
    private final double cooling;
    private final double massKg;
    private final VoxelShape alongX;
    private final VoxelShape alongZ;
    private final MapCodec<RadiatorBlock> codec;

    /** @param cooling W/K @param depth espessura em dezesseis avos de bloco */
    public RadiatorBlock(double cooling, double massKg, double depth, BlockBehaviour.Properties properties) {
        super(properties);
        this.cooling = cooling;
        this.massKg = massKg;
        double from = 8.0 - depth / 2.0;
        double to = 8.0 + depth / 2.0;
        this.alongX = Block.box(from, 0, 0, to, 16, 16);
        this.alongZ = Block.box(0, 0, from, 16, 16, to);
        this.codec = simpleCodec(p -> new RadiatorBlock(cooling, massKg, depth, p));
    }

    /** Zero se nao e um radiador. */
    static double cooling(BlockState state) {
        return state.getBlock() instanceof RadiatorBlock r ? r.cooling : 0.0;
    }

    @Override
    protected MapCodec<RadiatorBlock> codec() {
        return codec;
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
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(FACING).getAxis() == Direction.Axis.X ? alongX : alongZ;
    }

    @Override
    public double massKg(BlockState state) {
        return massKg;
    }
}

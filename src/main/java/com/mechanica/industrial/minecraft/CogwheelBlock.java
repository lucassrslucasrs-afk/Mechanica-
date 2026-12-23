package com.mechanica.industrial.minecraft;

import com.mechanica.api.network.Face;
import com.mechanica.mechanical.grid.Cog;
import com.mojang.serialization.MapCodec;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Engrenagem num eixo. A grande passa do bloco: so o miolo tem colisao. */
public final class CogwheelBlock extends AxisPartBlock implements Transmitter {
    private static final VoxelShape X = Block.box(5, 0, 0, 11, 16, 16);
    private static final VoxelShape Y = Block.box(0, 5, 0, 16, 11, 16);
    private static final VoxelShape Z = Block.box(0, 0, 5, 16, 16, 11);

    private final Cog.Size size;
    private final MapCodec<CogwheelBlock> codec;

    public CogwheelBlock(Cog.Size size, BlockBehaviour.Properties properties) {
        super(properties);
        this.size = size;
        this.codec = simpleCodec(p -> new CogwheelBlock(size, p));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return codec;
    }

    @Override
    protected boolean followsNeighbor() {
        return true;
    }

    @Override
    public Set<Face> ends(BlockState state) {
        return axisEnds(state);
    }

    @Override
    public Cog cog(BlockState state) {
        return new Cog(axis(state), size);
    }

    @Override
    protected Component details(ShaftNodeBlockEntity part) {
        return Component.translatable("machine.mechanica.teeth", size.teeth());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(AXIS)) {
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

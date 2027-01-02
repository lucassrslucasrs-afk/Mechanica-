package com.mechanica.electrical.minecraft;

import com.mechanica.structures.minecraft.FixedMass;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Torre de turbina: tubo de aco que se empilha e leva por dentro o cabo da nacele ate o chao. Cabos encostam em qualquer lado;
 * quanto mais alta, mais vento.
 */
public final class WindTowerBlock extends BaseEntityBlock implements WireEnd, FixedMass {
    public static final MapCodec<WindTowerBlock> CODEC = simpleCodec(WindTowerBlock::new);
    private static final VoxelShape TUBE = Block.box(3, 0, 3, 13, 16, 13);

    public WindTowerBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<WindTowerBlock> codec() {
        return CODEC;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return TUBE;
    }

    @Override
    public boolean hasWireEnd(BlockState state, Direction side) {
        return true;
    }

    @Override
    public double massKg(BlockState state) {
        return 180.0;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new WindTowerBlockEntity(pos, state);
    }
}

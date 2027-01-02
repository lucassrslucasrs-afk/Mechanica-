package com.mechanica.electrical.minecraft;

import com.mechanica.industrial.minecraft.OperableBlock;
import com.mechanica.registry.ModBlockEntities;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Painel solar de um metro quadrado, 250 W com o sol a pino. Deitado recebe o seno da altura do sol; o rastreador gira para
 * o sol e recebe tudo, gastando 10 W no motor. Paineis encostados se ligam uns nos outros e nos cabos pelos lados e por baixo.
 */
public final class SolarPanelBlock extends OperableBlock implements WireEnd {
    private static final VoxelShape FLAT = Block.box(0, 0, 0, 16, 6, 16);
    private static final VoxelShape POST = Block.box(0, 0, 0, 16, 12, 16);
    private final boolean tracking;
    private final MapCodec<SolarPanelBlock> codec;

    public SolarPanelBlock(boolean tracking, BlockBehaviour.Properties properties) {
        super(properties);
        this.tracking = tracking;
        this.codec = simpleCodec(p -> new SolarPanelBlock(tracking, p));
    }

    public boolean tracking() {
        return tracking;
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return codec;
    }

    /** O rastreador desenha o painel girando; a base fica no modelo. */
    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return tracking ? POST : FLAT;
    }

    @Override
    public boolean hasWireEnd(BlockState state, Direction side) {
        return side != Direction.UP;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SolarPanelBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, ModBlockEntities.SOLAR_PANEL.get(), SolarPanelBlockEntity::serverTick);
    }
}

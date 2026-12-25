package com.mechanica.industrial.minecraft;

import com.mechanica.industrial.water.WheelSize;
import com.mechanica.registry.ModBlockEntities;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Roda de agua: so o cubo ocupa lugar, e o eixo o atravessa. Fica sempre em pe. */
public final class WaterWheelBlock extends AxisPartBlock {
    private static final VoxelShape HUB = Block.box(3, 3, 3, 13, 13, 13);

    private final WheelSize size;
    private final MapCodec<WaterWheelBlock> codec;

    public WaterWheelBlock(WheelSize size, BlockBehaviour.Properties properties) {
        super(properties);
        this.size = size;
        this.codec = simpleCodec(p -> new WaterWheelBlock(size, p));
        registerDefaultState(defaultBlockState().setValue(AXIS, Direction.Axis.X));
    }

    public WheelSize size() {
        return size;
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return codec;
    }

    /** Presa na lateral de um bloco, sai dele; no chao ou no teto, fica de frente para quem a poe. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction.Axis axis = context.getClickedFace().getAxis();
        return defaultBlockState().setValue(AXIS, axis == Direction.Axis.Y ? context.getHorizontalDirection().getAxis() : axis);
    }

    @Override
    protected Component details(ShaftNodeBlockEntity part) {
        return part instanceof WaterWheelBlockEntity wheel ? wheel.describe() : null;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return HUB;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new WaterWheelBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, ModBlockEntities.WATER_WHEEL.get(), WaterWheelBlockEntity::serverTick);
    }
}

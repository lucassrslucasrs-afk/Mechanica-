package com.mechanica.electrical.minecraft;

import com.mechanica.industrial.minecraft.OperableBlock;
import com.mechanica.registry.ModBlockEntities;
import com.mechanica.structures.vehicle.RotorSpec;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Nacele de turbina eolica: gerador, caixa de engrenagens, controle das pas e motor que vira a nacele para o vento. As pas de
 * rotor (madeira, aco, composta ou gigante) entram clicando com elas; duas ou tres. A energia sai por baixo, para a torre.
 */
public final class WindTurbineBlock extends OperableBlock implements WireEnd {
    public static final MapCodec<WindTurbineBlock> CODEC = simpleCodec(WindTurbineBlock::new);
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final int MAX_BLADES = 3;
    public static final IntegerProperty BLADES = IntegerProperty.create("blades", 0, MAX_BLADES);
    public static final IntegerProperty BLADE = IntegerProperty.create("blade", 0, RotorSpec.Blade.values().length - 1);
    private static final VoxelShape BODY = Block.box(2, 2, 0, 14, 14, 16);

    public WindTurbineBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(BLADES, 0).setValue(BLADE, 1));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, BLADES, BLADE);
    }

    public static RotorSpec.Blade blade(BlockState state) {
        return RotorSpec.Blade.values()[state.getValue(BLADE)];
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    /** A nacele gira com o vento: quem a desenha e o renderizador. */
    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return BODY;
    }

    @Override
    public boolean hasWireEnd(BlockState state, Direction side) {
        return side == Direction.DOWN;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new WindTurbineBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? createTickerHelper(type, ModBlockEntities.WIND_TURBINE.get(), WindTurbineBlockEntity::clientTick)
                : createTickerHelper(type, ModBlockEntities.WIND_TURBINE.get(), WindTurbineBlockEntity::serverTick);
    }
}

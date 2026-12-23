package com.mechanica.structures.minecraft;

import com.mechanica.structures.vehicle.VehicleBlock;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Asa. Clicar agachado com a mao vazia a poe em pe, como deriva. */
public class AirfoilBlock extends HorizontalDirectionalBlock implements VehiclePart {
    public static final MapCodec<AirfoilBlock> CODEC = simpleCodec(AirfoilBlock::new);
    public static final BooleanProperty UPRIGHT = BooleanProperty.create("upright");
    private static final double MASS_KG = 12.0;
    private static final VoxelShape FLAT = Block.box(0, 6, 0, 16, 10, 16);
    private static final VoxelShape FIN_NORTH_SOUTH = Block.box(6, 0, 0, 10, 16, 16);
    private static final VoxelShape FIN_EAST_WEST = Block.box(0, 0, 6, 16, 16, 10);

    public AirfoilBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(UPRIGHT, false));
    }

    @Override
    protected MapCodec<? extends AirfoilBlock> codec() {
        return CODEC;
    }

    protected VehicleBlock.Kind kind() {
        return VehicleBlock.Kind.WING;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, UPRIGHT);
    }

    /** O bordo de ataque fica para onde o jogador olha. Encostada numa asa, continua como ela. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState against = context.getLevel().getBlockState(context.getClickedPos().relative(context.getClickedFace().getOpposite()));
        return against.getBlock() instanceof AirfoilBlock ? defaultBlockState().setValue(FACING, against.getValue(FACING)).setValue(UPRIGHT, against.getValue(UPRIGHT))
                : defaultBlockState().setValue(FACING, context.getHorizontalDirection());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!player.isShiftKeyDown()) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            level.setBlock(pos, state.cycle(UPRIGHT), Block.UPDATE_ALL);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return !state.getValue(UPRIGHT) ? FLAT : state.getValue(FACING).getAxis() == Direction.Axis.Z ? FIN_NORTH_SOUTH : FIN_EAST_WEST;
    }

    @Override
    public VehicleBlock vehicleBlock(BlockState state) {
        return VehicleBlock.wing(kind(), state.getValue(UPRIGHT));
    }

    @Override
    public double massKg(BlockState state) {
        return MASS_KG;
    }
}

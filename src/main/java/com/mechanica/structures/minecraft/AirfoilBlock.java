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
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Asa. Clicar agachado com a mao vazia inclina: reta, levantando o lado esquerdo (22,5 e 45 graus), o direito, e em pe,
 * como deriva. Esquerda e direita sao as do piloto, olhando para onde aponta o bordo de ataque. Duas metades com a ponta para cima fazem diedro; a 45
 * graus, uma cauda em V.
 */
public class AirfoilBlock extends HorizontalDirectionalBlock implements VehiclePart {
    public static final MapCodec<AirfoilBlock> CODEC = simpleCodec(AirfoilBlock::new);
    public static final BooleanProperty UPRIGHT = BooleanProperty.create("upright");
    /** 0 reta; 1 e 2 levantam o lado esquerdo 22,5 e 45 graus; 3 e 4, o direito. */
    public static final IntegerProperty TILT = IntegerProperty.create("tilt", 0, 4);
    /** Rasgada ou torta: esforco demais no ar ou batida. So a troca conserta. */
    public static final BooleanProperty TORN = BooleanProperty.create("torn");
    private static final double STEP = Math.toRadians(22.5);
    private static final double MASS_KG = 12.0;
    private static final VoxelShape FLAT = Block.box(0, 6, 0, 16, 10, 16);
    private static final VoxelShape FIN_NORTH_SOUTH = Block.box(6, 0, 0, 10, 16, 16);
    private static final VoxelShape FIN_EAST_WEST = Block.box(0, 0, 6, 16, 16, 10);

    public AirfoilBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(UPRIGHT, false).setValue(TILT, 0).setValue(TORN, false));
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
        builder.add(FACING, UPRIGHT, TILT, TORN);
    }

    /** O bordo de ataque fica para onde o jogador olha. Encostada numa asa, continua como ela. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState against = context.getLevel().getBlockState(context.getClickedPos().relative(context.getClickedFace().getOpposite()));
        return against.getBlock() instanceof AirfoilBlock ? defaultBlockState().setValue(FACING, against.getValue(FACING)).setValue(UPRIGHT, against.getValue(UPRIGHT)).setValue(TILT, against.getValue(TILT))
                : defaultBlockState().setValue(FACING, context.getHorizontalDirection());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!player.isShiftKeyDown()) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            level.setBlock(pos, next(state), Block.UPDATE_ALL);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Reta, esquerda 22,5 e 45, direita 22,5 e 45, em pe, e volta. */
    public static BlockState next(BlockState state) {
        if (state.getValue(UPRIGHT)) {
            return state.setValue(UPRIGHT, false).setValue(TILT, 0);
        }
        int tilt = state.getValue(TILT);
        return tilt < 4 ? state.setValue(TILT, tilt + 1) : state.setValue(TILT, 0).setValue(UPRIGHT, true);
    }

    /** Inclinacao em radianos: positiva levanta o lado esquerdo. */
    public static double tilt(BlockState state) {
        int t = state.getValue(UPRIGHT) ? 0 : state.getValue(TILT);
        return t == 0 ? 0.0 : t <= 2 ? t * STEP : -(t - 2) * STEP;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return !state.getValue(UPRIGHT) ? FLAT : state.getValue(FACING).getAxis() == Direction.Axis.Z ? FIN_NORTH_SOUTH : FIN_EAST_WEST;
    }

    @Override
    public VehicleBlock vehicleBlock(BlockState state) {
        return VehicleBlock.wing(kind(), state.getValue(UPRIGHT), LevelStructureView.toFace(state.getValue(FACING)), tilt(state), state.getValue(TORN));
    }

    @Override
    public double massKg(BlockState state) {
        return MASS_KG;
    }
}

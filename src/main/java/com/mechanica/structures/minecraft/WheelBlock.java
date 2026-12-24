package com.mechanica.structures.minecraft;

import com.mechanica.registry.ModSounds;
import com.mechanica.structures.vehicle.Suspension;
import com.mechanica.structures.vehicle.VehicleBlock;
import com.mechanica.structures.vehicle.WheelSize;
import com.mechanica.structures.vehicle.WheelSpec;
import com.mechanica.world.effect.Effects;
import com.mojang.serialization.MapCodec;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Roda com suspensao. O eixo aponta para {@code facing}, de lado em relacao a frente do veiculo. Um clique com a mao vazia troca a
 * suspensao, e agachado, o tamanho.
 */
public final class WheelBlock extends HorizontalDirectionalBlock implements VehiclePart, EntityBlock {
    public static final MapCodec<WheelBlock> CODEC = simpleCodec(WheelBlock::new);
    /** Indice em {@link WheelSize}. */
    public static final IntegerProperty TIRE = IntegerProperty.create("tire", 0, WheelSize.values().length - 1);
    /** Indice em {@link Suspension}. */
    public static final IntegerProperty SPRING = IntegerProperty.create("spring", 0, Suspension.values().length - 1);
    /** A parte de baixo rola sobre degraus de meio bloco em vez de bater neles. */
    private static final VoxelShape SOLID = Block.box(0, 8, 0, 16, 16, 16);
    /** As maiores passam por cima de um bloco inteiro. */
    private static final VoxelShape HIGH = Block.box(0, 12, 0, 16, 16, 16);

    public WheelBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(TIRE, 0).setValue(SPRING, 0));
    }

    public static WheelSpec spec(BlockState state) {
        return new WheelSpec(WheelSize.values()[state.getValue(TIRE)], Suspension.values()[state.getValue(SPRING)]);
    }

    @Override
    protected MapCodec<WheelBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, TIRE, SPRING);
    }

    /** Num lado do veiculo, o eixo sai dele; embaixo, fica de lado para quem coloca. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction face = context.getClickedFace();
        return defaultBlockState().setValue(FACING, face.getAxis().isHorizontal() ? face : context.getHorizontalDirection().getClockWise());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide) {
            BlockState now = state.cycle(player.isShiftKeyDown() ? TIRE : SPRING);
            level.setBlock(pos, now, Block.UPDATE_ALL);
            Effects.play(level, pos, ModSounds.ADJUST, 0.6F, player.isShiftKeyDown() ? 0.8F : 1.0F);
            WheelSpec spec = spec(now);
            player.displayClientMessage(Component.translatable("vehicle.mechanica.wheel", spec.size().diameter(),
                    Component.translatable("vehicle.mechanica.suspension." + spec.suspension().name().toLowerCase(Locale.ROOT))), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(TIRE) == 0 ? SOLID : HIGH;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new VehiclePartBlockEntity(pos, state);
    }

    @Override
    public VehicleBlock vehicleBlock(BlockState state) {
        return VehicleBlock.wheel(spec(state));
    }

    @Override
    public double massKg(BlockState state) {
        return spec(state).size().massKg();
    }
}

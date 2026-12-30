package com.mechanica.structures.minecraft;

import com.mechanica.registry.ModItems;
import com.mechanica.structures.vehicle.RotorSpec;
import com.mechanica.structures.vehicle.VehicleBlock;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Cubo de rotor: as pas entram uma a uma, clicando com elas. Todas do mesmo tipo; de 2 a 6. Virado para cima sustenta,
 * de lado vira rotor de cauda. Com a mao vazia troca o sentido do giro; agachado, tira uma pa.
 */
public final class RotorHubBlock extends DirectionalBlock implements VehiclePart, EntityBlock {
    public static final MapCodec<RotorHubBlock> CODEC = simpleCodec(RotorHubBlock::new);
    public static final IntegerProperty BLADES = IntegerProperty.create("blades", 0, RotorSpec.MAX_BLADES);
    /** Indice em {@link RotorSpec.Blade}. */
    public static final IntegerProperty BLADE = IntegerProperty.create("blade", 0, RotorSpec.Blade.values().length - 1);
    public static final BooleanProperty REVERSED = BooleanProperty.create("reversed");
    private static final double HUB_KG = 25.0;
    private static final VoxelShape HUB = Block.box(4, 4, 4, 12, 12, 12);

    public RotorHubBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.UP).setValue(BLADES, 0).setValue(BLADE, 0).setValue(REVERSED, false));
    }

    public static RotorSpec.Blade blade(BlockState state) {
        return RotorSpec.Blade.values()[state.getValue(BLADE)];
    }

    /** Nulo com menos de duas pas: um cubo sem rotor. */
    public static RotorSpec spec(BlockState state) {
        int n = state.getValue(BLADES);
        return n < RotorSpec.MIN_BLADES ? null : new RotorSpec(n, blade(state), state.getValue(REVERSED));
    }

    @Override
    protected MapCodec<RotorHubBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, BLADES, BLADE, REVERSED);
    }

    /** O cubo fica preso no bloco clicado, com as pas para o outro lado. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getClickedFace());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(stack.getItem() instanceof RotorBladeItem item)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide) {
            int n = state.getValue(BLADES);
            if (n > 0 && blade(state) != item.blade()) {
                player.displayClientMessage(Component.translatable("vehicle.mechanica.rotor.mixed"), true);
            } else if (n >= RotorSpec.MAX_BLADES) {
                player.displayClientMessage(Component.translatable("vehicle.mechanica.rotor.full", RotorSpec.MAX_BLADES), true);
            } else {
                stack.consume(1, player);
                BlockState now = state.setValue(BLADES, n + 1).setValue(BLADE, item.blade().ordinal());
                level.setBlock(pos, now, Block.UPDATE_ALL);
                tell(player, now);
            }
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide) {
            BlockState now = state;
            if (player.isShiftKeyDown() && state.getValue(BLADES) > 0) {
                now = state.setValue(BLADES, state.getValue(BLADES) - 1);
                if (!player.hasInfiniteMaterials()) {
                    ItemStack back = new ItemStack(ModItems.ROTOR_BLADES.get(blade(state)).get());
                    if (!player.getInventory().add(back)) {
                        Block.popResource(level, pos, back);
                    }
                }
            } else if (!player.isShiftKeyDown()) {
                now = state.cycle(REVERSED);
            }
            level.setBlock(pos, now, Block.UPDATE_ALL);
            tell(player, now);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    private static void tell(Player player, BlockState state) {
        RotorSpec r = spec(state);
        String way = Component.translatable(state.getValue(REVERSED) ? "vehicle.mechanica.rotor.reversed" : "vehicle.mechanica.rotor.normal").getString();
        player.displayClientMessage(r == null ? Component.translatable("vehicle.mechanica.rotor.empty", state.getValue(BLADES), RotorSpec.MIN_BLADES)
                : Component.translatable("vehicle.mechanica.rotor", r.blades(), Math.round(r.diameterMeters()), Math.round(r.maxWatts() / 1000.0), way), true);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return HUB;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new VehiclePartBlockEntity(pos, state);
    }

    @Override
    public VehicleBlock vehicleBlock(BlockState state) {
        RotorSpec r = spec(state);
        return r == null ? null : VehicleBlock.rotor(LevelStructureView.toFace(state.getValue(FACING)), r);
    }

    @Override
    public double massKg(BlockState state) {
        return HUB_KG + state.getValue(BLADES) * blade(state).massKg();
    }
}

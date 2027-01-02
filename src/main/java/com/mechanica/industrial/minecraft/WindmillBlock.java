package com.mechanica.industrial.minecraft;

import com.mechanica.registry.ModBlockEntities;
import com.mechanica.registry.ModItems;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Cabeca de moinho de vento, em cima de uma torre livre. As velas entram uma a uma, clicando com elas (de 2 a 8); o eixo sai por
 * baixo, como num moinho de torre de verdade. Sem cauda a cabeca fica parada para o lado em que foi posta; com a cauda ela
 * vira sozinha para o vento. Agachado tira uma vela (e, sem velas, a cauda).
 */
public final class WindmillBlock extends ShaftPartBlock {
    public static final MapCodec<WindmillBlock> CODEC = simpleCodec(WindmillBlock::new);
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final int MAX_SAILS = 8;
    public static final IntegerProperty SAILS = IntegerProperty.create("sails", 0, MAX_SAILS);
    public static final BooleanProperty TAIL = BooleanProperty.create("tail");
    private static final VoxelShape BASE = Block.box(2, 0, 2, 14, 12, 14);

    public WindmillBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(SAILS, 0).setValue(TAIL, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, SAILS, TAIL);
    }

    /** As velas ficam de frente para quem pos. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return BASE;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        boolean sail = stack.is(ModItems.WINDMILL_SAIL.get());
        boolean tail = stack.is(ModItems.WINDMILL_TAIL.get());
        if (!sail && !tail) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide) {
            if (sail && state.getValue(SAILS) >= MAX_SAILS) {
                player.displayClientMessage(Component.translatable("renewable.mechanica.windmill.full", MAX_SAILS), true);
            } else if (tail && state.getValue(TAIL)) {
                player.displayClientMessage(Component.translatable("renewable.mechanica.windmill.has_tail"), true);
            } else {
                stack.consume(1, player);
                BlockState now = sail ? state.setValue(SAILS, state.getValue(SAILS) + 1) : state.setValue(TAIL, true);
                level.setBlock(pos, now, Block.UPDATE_ALL);
                player.displayClientMessage(Component.translatable(sail ? "renewable.mechanica.windmill.sails" : "renewable.mechanica.windmill.tail_on", now.getValue(SAILS)), true);
            }
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected boolean adjust(BlockState state, Level level, BlockPos pos, Player player) {
        int n = state.getValue(SAILS);
        if (n == 0 && !state.getValue(TAIL)) {
            return false;
        }
        ItemStack back = new ItemStack(n > 0 ? ModItems.WINDMILL_SAIL.get() : ModItems.WINDMILL_TAIL.get());
        level.setBlock(pos, n > 0 ? state.setValue(SAILS, n - 1) : state.setValue(TAIL, false), Block.UPDATE_ALL);
        if (!player.hasInfiniteMaterials() && !player.getInventory().add(back)) {
            Block.popResource(level, pos, back);
        }
        return true;
    }

    /** Quebrado, as velas e a cauda caem junto. */
    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!moved && !state.is(newState.getBlock()) && !level.isClientSide) {
            if (state.getValue(SAILS) > 0) {
                Block.popResource(level, pos, new ItemStack(ModItems.WINDMILL_SAIL.get(), state.getValue(SAILS)));
            }
            if (state.getValue(TAIL)) {
                Block.popResource(level, pos, new ItemStack(ModItems.WINDMILL_TAIL.get()));
            }
        }
        super.onRemove(state, level, pos, newState, moved);
    }

    @Override
    protected Component details(ShaftNodeBlockEntity part) {
        return part instanceof WindmillBlockEntity mill ? mill.describe() : null;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new WindmillBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, ModBlockEntities.WINDMILL.get(), WindmillBlockEntity::serverTick);
    }

    /** Para onde as velas olham quando a cabeca esta parada, em radianos a partir do norte. */
    public static double facingYaw(BlockState state) {
        return com.mechanica.renewable.minecraft.Breeze.yaw(state.getValue(FACING));
    }
}

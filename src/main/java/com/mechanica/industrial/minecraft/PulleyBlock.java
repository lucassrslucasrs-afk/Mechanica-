package com.mechanica.industrial.minecraft;

import com.mechanica.mechanical.grid.BeltKind;
import com.mechanica.registry.ModItems;
import com.mechanica.world.access.AccessControl;
import com.mojang.serialization.MapCodec;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Polia. Clicar em duas com uma correia, ou com correntes, liga uma a outra; agachado tira a correia. */
public final class PulleyBlock extends AxisPartBlock {
    public static final MapCodec<PulleyBlock> CODEC = simpleCodec(PulleyBlock::new);
    private static final VoxelShape X = Block.box(0, 1, 1, 16, 15, 15);
    private static final VoxelShape Y = Block.box(1, 0, 1, 15, 16, 15);
    private static final VoxelShape Z = Block.box(1, 1, 0, 15, 15, 16);
    /** Primeira polia clicada por cada jogador. So o servidor usa. */
    private static final Map<Player, GlobalPos> STARTED = new WeakHashMap<>();

    public PulleyBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<PulleyBlock> codec() {
        return CODEC;
    }

    @Override
    protected boolean followsNeighbor() {
        return true;
    }

    /** O que este item faz entre polias; nulo se nada. */
    private static BeltKind kind(ItemStack stack) {
        return stack.is(ModItems.DRIVE_BELT.get()) ? BeltKind.BELT : stack.is(Items.CHAIN) ? BeltKind.CHAIN : null;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hit) {
        BeltKind kind = kind(stack);
        if (kind == null) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof PulleyBlockEntity pulley && AccessControl.check(player, pulley)) {
            player.displayClientMessage(click(pulley, kind, stack, player), true);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    private static Component click(PulleyBlockEntity pulley, BeltKind kind, ItemStack stack, Player player) {
        Level level = pulley.getLevel();
        BlockPos pos = pulley.getBlockPos();
        if (pulley.partner() != null) {
            return Component.translatable("belt.mechanica.occupied");
        }
        GlobalPos here = GlobalPos.of(level.dimension(), pos);
        GlobalPos start = STARTED.remove(player);
        if (start == null || start.equals(here) || !start.dimension().equals(here.dimension()) || !level.isLoaded(start.pos())
                || !(level.getBlockEntity(start.pos()) instanceof PulleyBlockEntity first) || first.partner() != null) {
            STARTED.put(player, here);
            return Component.translatable("belt.mechanica.first");
        }
        double across = Math.sqrt(pos.distSqr(first.getBlockPos()));
        double along = pos.get(pulley.getBlockState().getValue(AXIS)) - first.getBlockPos().get(pulley.getBlockState().getValue(AXIS));
        BeltKind.Problem problem = kind.check(pulley.getBlockState().getValue(AXIS) == first.getBlockState().getValue(AXIS), along, across);
        if (problem == BeltKind.Problem.NOT_ALIGNED) {
            return Component.translatable("belt.mechanica.not_aligned");
        }
        if (problem == BeltKind.Problem.TOO_FAR) {
            return Component.translatable("belt.mechanica.too_far", kind.reach());
        }
        int cost = kind.cost(across);
        if (stack.getCount() < cost && !player.hasInfiniteMaterials()) {
            STARTED.put(player, start);
            return Component.translatable("belt.mechanica.not_enough", cost);
        }
        first.attach(pulley, kind, cost);
        stack.consume(cost, player);
        return Component.translatable("belt.mechanica.joined");
    }

    static ItemStack items(BeltKind kind, int count) {
        return new ItemStack(kind == BeltKind.BELT ? ModItems.DRIVE_BELT.get() : Items.CHAIN, count);
    }

    @Override
    protected boolean adjust(BlockState state, Level level, BlockPos pos, Player player) {
        if (!(level.getBlockEntity(pos) instanceof PulleyBlockEntity pulley)) {
            return false;
        }
        ItemStack belt = pulley.detach();
        if (belt.isEmpty()) {
            return false;
        }
        player.getInventory().placeItemBackInInventory(belt);
        return true;
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof PulleyBlockEntity pulley) {
            Block.popResource(level, pos, pulley.detach());
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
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
        return new PulleyBlockEntity(pos, state);
    }
}

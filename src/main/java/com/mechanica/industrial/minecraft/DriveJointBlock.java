package com.mechanica.industrial.minecraft;

import com.mechanica.api.network.Face;
import com.mechanica.mechanical.grid.DriveBar;
import com.mechanica.structures.minecraft.LevelStructureView;
import com.mechanica.world.access.AccessControl;
import com.mojang.serialization.MapCodec;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Carda: o eixo entra por tras, e uma barra sai pela frente, na diagonal, ate outro carda. Agachado, tira a barra. */
public final class DriveJointBlock extends ShaftPartBlock implements Transmitter {
    public static final MapCodec<DriveJointBlock> CODEC = simpleCodec(DriveJointBlock::new);
    /** Para onde a barra sai. */
    public static final DirectionProperty FACING = BlockStateProperties.FACING;
    private static final VoxelShape SHAPE = Block.box(3, 3, 3, 13, 13, 13);
    /** Distancia entre os pontos olhados ao longo da barra (blocos). */
    private static final double LOOK_STEP = 0.25;
    /** Primeiro carda clicado por cada jogador. So o servidor usa. */
    private static final Map<Player, GlobalPos> STARTED = new WeakHashMap<>();

    public DriveJointBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<DriveJointBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    /** Preso no bloco clicado, de costas para ele. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getClickedFace());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.setValue(FACING, mirror.mirror(state.getValue(FACING)));
    }

    @Override
    public Set<Face> ends(BlockState state) {
        return Set.of(LevelStructureView.toFace(state.getValue(FACING).getOpposite()));
    }

    // ---------- barra ----------

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hit) {
        if (!(stack.getItem() instanceof DriveshaftItem bar)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof DriveJointBlockEntity joint && AccessControl.check(player, joint)) {
            player.displayClientMessage(click(joint, bar, stack, player), true);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    private static Component click(DriveJointBlockEntity joint, DriveshaftItem bar, ItemStack stack, Player player) {
        Level level = joint.getLevel();
        BlockPos pos = joint.getBlockPos();
        if (joint.partner() != null) {
            return Component.translatable("drive_joint.mechanica.occupied");
        }
        GlobalPos here = GlobalPos.of(level.dimension(), pos);
        GlobalPos start = STARTED.remove(player);
        if (start == null || start.equals(here) || !start.dimension().equals(here.dimension()) || !level.isLoaded(start.pos())
                || !(level.getBlockEntity(start.pos()) instanceof DriveJointBlockEntity first) || first.partner() != null) {
            STARTED.put(player, here);
            return Component.translatable("drive_joint.mechanica.first");
        }
        BlockPos to = pos.subtract(first.getBlockPos());
        DriveBar.Problem problem = DriveBar.check(bar.kind(), LevelStructureView.toGridPos(to), LevelStructureView.toFace(first.front()), LevelStructureView.toFace(joint.front()));
        if (problem == DriveBar.Problem.TOO_BENT) {
            return Component.translatable("drive_joint.mechanica.too_bent");
        }
        if (problem == DriveBar.Problem.TOO_FAR) {
            return Component.translatable("drive_joint.mechanica.too_far", bar.kind().reach());
        }
        BlockPos wall = inTheWay(level, first.getBlockPos(), pos);
        if (wall != null) {
            return Component.translatable("drive_joint.mechanica.in_the_way", level.getBlockState(wall).getBlock().getName());
        }
        first.attach(joint, bar.kind(), 1);
        stack.consume(1, player);
        return Component.translatable("drive_joint.mechanica.joined");
    }

    /** Primeiro bloco solido entre os dois, ou nulo. So na hora de ligar: depois, como a correia, a barra atravessa. */
    private static BlockPos inTheWay(Level level, BlockPos a, BlockPos b) {
        Vec3 from = Vec3.atCenterOf(a);
        Vec3 to = Vec3.atCenterOf(b);
        int steps = (int) Math.ceil(from.distanceTo(to) / LOOK_STEP);
        for (int i = 1; i < steps; i++) {
            BlockPos at = BlockPos.containing(from.lerp(to, (double) i / steps));
            if (!at.equals(a) && !at.equals(b) && level.getBlockState(at).isCollisionShapeFullBlock(level, at)) {
                return at;
            }
        }
        return null;
    }

    @Override
    protected boolean adjust(BlockState state, Level level, BlockPos pos, Player player) {
        ItemStack bar = level.getBlockEntity(pos) instanceof DriveJointBlockEntity joint ? joint.detach() : ItemStack.EMPTY;
        if (bar.isEmpty()) {
            return false;
        }
        player.getInventory().placeItemBackInInventory(bar);
        return true;
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof DriveJointBlockEntity joint) {
            Block.popResource(level, pos, joint.detach());
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new DriveJointBlockEntity(pos, state);
    }
}

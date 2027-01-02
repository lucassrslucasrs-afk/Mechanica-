package com.mechanica.structures.minecraft;

import com.mechanica.structures.tether.Tether;
import com.mojang.serialization.MapCodec;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Olhal: chapa de aco com um anel, onde cabo, barra de reboque e mola se prendem. Vai no chao, numa parede ou num veiculo;
 * quebrar solta o que estava preso.
 */
public final class AnchorBlock extends DirectionalBlock implements FixedMass {
    public static final MapCodec<AnchorBlock> CODEC = simpleCodec(AnchorBlock::new);

    public AnchorBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.UP));
    }

    @Override
    protected MapCodec<AnchorBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getClickedFace());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(FACING)) {
            case UP -> Block.box(3, 0, 3, 13, 7, 13);
            case DOWN -> Block.box(3, 9, 3, 13, 16, 13);
            case NORTH -> Block.box(3, 3, 9, 13, 13, 16);
            case SOUTH -> Block.box(3, 3, 0, 13, 13, 7);
            case WEST -> Block.box(9, 3, 3, 16, 13, 13);
            case EAST -> Block.box(0, 3, 3, 7, 13, 13);
        };
    }

    @Override
    public double massKg(BlockState state) {
        return 12.0;
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!moved && !state.is(newState.getBlock()) && level instanceof ServerLevel server) { // montar ou desmontar move, nao solta
            loose(server, pos);
        }
        super.onRemove(state, level, pos, newState, moved);
    }

    /** Solta as ligacoes presas neste bloco do mundo e devolve os itens. */
    static void loose(ServerLevel level, BlockPos pos) {
        StructureManager manager = StructureManager.get(level);
        for (Tether t : manager.unlink(Tether.End.world(LevelStructureView.toGridPos(pos)))) {
            Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, new ItemStack(TetherItem.item(t.kind())));
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, context, lines, flag);
        lines.add(Component.translatable("tether.mechanica.anchor_hint").withStyle(ChatFormatting.GRAY));
    }
}

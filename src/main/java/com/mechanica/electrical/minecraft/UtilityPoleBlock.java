package com.mechanica.electrical.minecraft;

import com.mechanica.registry.ModItems;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Poste com isolador: o cabo aereo vai de um poste a outro por cima, e um cabo comum liga o poste a rede por qualquer lado.
 * Postes empilhados conduzem. O de madeira vence vaos de ate 24 m; o de aco, ate 48 m.
 */
public final class UtilityPoleBlock extends BaseEntityBlock implements WireEnd {
    private static final VoxelShape POST = Block.box(5, 0, 5, 11, 16, 11);
    private final int reach;
    private final MapCodec<UtilityPoleBlock> codec;

    public UtilityPoleBlock(int reach, BlockBehaviour.Properties properties) {
        super(properties);
        this.reach = reach;
        this.codec = simpleCodec(p -> new UtilityPoleBlock(reach, p));
    }

    /** Maior vao que este poste segura (m). */
    public int reach() {
        return reach;
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return codec;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return POST;
    }

    @Override
    public boolean hasWireEnd(BlockState state, Direction side) {
        return true;
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!moved && !state.is(newState.getBlock()) && level instanceof ServerLevel server) {
            int n = LevelWires.get(server).unspan(server, pos);
            if (n > 0) {
                Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, new ItemStack(ModItems.AERIAL_CABLE.get(), n));
            }
        }
        super.onRemove(state, level, pos, newState, moved);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new UtilityPoleBlockEntity(pos, state);
    }
}

package com.mechanica.structures.minecraft;

import com.mechanica.electrical.minecraft.AssembledMotorBlock;
import com.mechanica.industrial.minecraft.LinkedShaftBlockEntity;
import com.mechanica.structures.assembly.QuarterTurn;
import com.mechanica.structures.assembly.StructureWorld;
import com.mechanica.structures.selection.BlockTraits;
import com.mechanica.structures.selection.GridPos;
import java.util.List;
import java.util.function.ToDoubleFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Clearable;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;

/** Edicao do mundo do servidor pela montagem. Usar so na thread do servidor. */
public final class LevelStructureWorld implements StructureWorld<BlockSnapshot> {
    /** Envia aos clientes, mas nao avisa vizinhos, nao recalcula formas e nao solta itens. */
    private static final int SILENT = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS
            | Block.UPDATE_MOVE_BY_PISTON;

    private final ServerLevel level;
    private final LevelStructureView view;

    /** @param mass massa de um bloco, em kg (> 0) */
    public LevelStructureWorld(ServerLevel level, ToDoubleFunction<BlockState> mass) {
        this.level = level;
        this.view = new LevelStructureView(level, mass);
    }

    @Override
    public boolean isLoaded(GridPos pos) {
        return view.isLoaded(pos);
    }

    @Override
    public BlockTraits traits(GridPos pos) {
        return view.traits(pos);
    }

    /** De um bloco que nao esta no mundo. */
    BlockTraits traits(BlockState state) {
        return view.traits(state);
    }

    @Override
    public boolean canEdit(GridPos p) {
        BlockPos pos = LevelStructureView.toBlockPos(p);
        return level.isInWorldBounds(pos) && level.isLoaded(pos) && level.getWorldBorder().isWithinBounds(pos);
    }

    @Override
    public boolean isFree(GridPos p) {
        BlockState state = level.getBlockState(LevelStructureView.toBlockPos(p));
        return state.isAir() || state.canBeReplaced();
    }

    @Override
    public BlockSnapshot capture(GridPos p) {
        BlockPos pos = LevelStructureView.toBlockPos(p);
        BlockEntity be = level.getBlockEntity(pos);
        return new BlockSnapshot(PhysicsCoreBlock.running(AssembledEngineBlock.stopped(level.getBlockState(pos)), true), be == null ? null : AssembledMotorBlock.stopped(be.saveWithId(level.registryAccess()), level.getBlockState(pos)));
    }

    @Override
    public void clear(GridPos p) {
        BlockPos pos = LevelStructureView.toBlockPos(p);
        BlockState state = level.getBlockState(pos);
        // esvazia e retira a block entity ANTES do bloco: a retirada normal jogaria o conteudo no chao, e quem estiver
        // com o bau aberto nao pode continuar pegando itens do original
        BlockEntity be = level.getBlockEntity(pos);
        if (be != null) {
            Clearable.tryClear(be);
            level.removeBlockEntity(pos);
        }
        level.setBlock(pos, state.getFluidState().createLegacyBlock(), SILENT); // a agua do bloco fica no lugar
    }

    @Override
    public boolean place(GridPos p, BlockSnapshot block) {
        BlockPos pos = LevelStructureView.toBlockPos(p);
        BlockState state = PhysicsCoreBlock.running(block.state(), false);
        if (state.hasProperty(BlockStateProperties.WATERLOGGED)) {
            state = state.setValue(BlockStateProperties.WATERLOGGED, level.getFluidState(pos).getType() == Fluids.WATER);
        }
        level.setBlock(pos, state, SILENT);
        if (block.data() != null) {
            BlockEntity be = level.getBlockEntity(pos);
            if (be == null) {
                return false;
            }
            be.loadWithComponents(block.data().copy(), level.registryAccess());
            be.setChanged();
        }
        return true;
    }

    @Override
    public void restore(GridPos p, BlockSnapshot previous) {
        level.setBlock(LevelStructureView.toBlockPos(p), previous.state(), SILENT);
    }

    @Override
    public boolean holds(GridPos p, BlockSnapshot block) {
        return comparable(level.getBlockState(LevelStructureView.toBlockPos(p))) == comparable(block.state());
    }

    /** Sem o que muda sozinho entre a copia e o bloco no mundo. */
    private static BlockState comparable(BlockState block) {
        BlockState state = PhysicsCoreBlock.idle(block);
        return state.hasProperty(BlockStateProperties.WATERLOGGED) ? state.setValue(BlockStateProperties.WATERLOGGED, false) : state;
    }

    @Override
    public BlockSnapshot rotated(BlockSnapshot block, QuarterTurn turn) {
        Rotation rotation = switch (turn) {
            case NONE -> Rotation.NONE;
            case CLOCKWISE -> Rotation.CLOCKWISE_90;
            case HALF -> Rotation.CLOCKWISE_180;
            case COUNTERCLOCKWISE -> Rotation.COUNTERCLOCKWISE_90;
        };
        CompoundTag data = LinkedShaftBlockEntity.links(block.state()) ? LinkedShaftBlockEntity.turned(block.data(), rotation) : block.data();
        return new BlockSnapshot(block.state().rotate(rotation), data);
    }

    @Override
    public void settle(List<GridPos> changed) {
        for (GridPos p : changed) {
            PhysicsCoreBlock.readSignal(level, LevelStructureView.toBlockPos(p)); // antes dos avisos: sinal que ja existia nao e um sinal novo
        }
        for (GridPos p : changed) {
            BlockPos pos = LevelStructureView.toBlockPos(p);
            BlockState state = level.getBlockState(pos);
            state.updateNeighbourShapes(level, pos, Block.UPDATE_ALL);
            level.updateNeighborsAt(pos, state.getBlock());
        }
    }
}

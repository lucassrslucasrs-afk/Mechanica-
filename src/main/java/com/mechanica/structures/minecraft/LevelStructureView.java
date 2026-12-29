package com.mechanica.structures.minecraft;

import com.mechanica.api.network.Face;
import com.mechanica.structures.selection.BlockTraits;
import com.mechanica.structures.selection.GridPos;
import com.mechanica.structures.selection.Mobility;
import com.mechanica.structures.selection.StructureRole;
import com.mechanica.structures.selection.StructureView;
import java.util.function.ToDoubleFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.WallBannerBlock;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.WallTorchBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.material.PushReaction;

/** Le o mundo para a selecao, sem carregar chunks. */
public final class LevelStructureView implements StructureView {
    private final Level level;
    private final ToDoubleFunction<BlockState> mass;

    /** @param mass massa de um bloco, em kg (> 0) */
    public LevelStructureView(Level level, ToDoubleFunction<BlockState> mass) {
        this.level = level;
        this.mass = mass;
    }

    @Override
    public boolean isLoaded(GridPos p) {
        return level.isLoaded(toBlockPos(p));
    }

    @Override
    public BlockTraits traits(GridPos p) {
        BlockPos pos = toBlockPos(p);
        BlockState state = level.getBlockState(pos);
        if (state.isAir() || state.liquid() || state.canBeReplaced()) {
            return BlockTraits.AIR;
        }
        Mobility mobility = mobility(level, pos, state);
        double kg = mobility == Mobility.MOVABLE || mobility == Mobility.TERRAIN ? mass.applyAsDouble(state) + (state.hasBlockEntity() ? CargoMass.of(level, pos) : 0.0) : 0.0;
        return traits(state, mobility, kg);
    }

    /** De um bloco que nao esta no mundo. */
    BlockTraits traits(BlockState state) {
        return traits(state, Mobility.MOVABLE, mass.applyAsDouble(state));
    }

    private static BlockTraits traits(BlockState state, Mobility mobility, double kg) {
        boolean water = state.hasProperty(BlockStateProperties.WATERLOGGED) && state.getValue(BlockStateProperties.WATERLOGGED);
        Direction partner = partner(state);
        Direction support = support(state);
        return new BlockTraits(mobility, role(state), kg, support == null ? null : toFace(support),
                partner == null ? null : toFace(partner), water, Block.getId(state));
    }

    private static Mobility mobility(Level level, BlockPos pos, BlockState state) {
        if (state.is(StructureTags.IMMOVABLE) || state.getDestroySpeed(level, pos) < 0.0F) {
            return Mobility.IMMOVABLE;
        }
        if (state.is(StructureTags.JOINT)) {
            return Mobility.JOINT;
        }
        return state.is(StructureTags.TERRAIN) ? Mobility.TERRAIN : Mobility.MOVABLE;
    }

    private static StructureRole role(BlockState state) {
        if (state.is(StructureTags.FRAME)) {
            return StructureRole.FRAME;
        }
        if (state.is(StructureTags.CONTROLLER)) {
            return StructureRole.CONTROLLER;
        }
        return state.hasBlockEntity() ? StructureRole.STATEFUL : StructureRole.ORDINARY;
    }

    /** Lado da outra metade do bloco, ou nulo. */
    private static Direction partner(BlockState state) {
        if (state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)) {
            return state.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.LOWER ? Direction.UP : Direction.DOWN;
        }
        if (state.hasProperty(BlockStateProperties.BED_PART)) {
            Direction facing = state.getValue(BlockStateProperties.HORIZONTAL_FACING);
            return state.getValue(BlockStateProperties.BED_PART) == BedPart.FOOT ? facing : facing.getOpposite();
        }
        if (state.getBlock() instanceof ChestBlock && state.getValue(BlockStateProperties.CHEST_TYPE) != ChestType.SINGLE) {
            return ChestBlock.getConnectedDirection(state);
        }
        if (state.hasProperty(BlockStateProperties.EXTENDED) && state.getValue(BlockStateProperties.EXTENDED)
                && state.hasProperty(BlockStateProperties.FACING)) {
            return state.getValue(BlockStateProperties.FACING);
        }
        return null; // a cabeca do pistao e encontrada pela base, que aponta para ela
    }

    /** Lado em que o bloco se apoia, ou nulo se nao depende de outro. */
    private static Direction support(BlockState state) {
        if (state.hasProperty(BlockStateProperties.ATTACH_FACE)) {
            AttachFace face = state.getValue(BlockStateProperties.ATTACH_FACE);
            return face == AttachFace.FLOOR ? Direction.DOWN : face == AttachFace.CEILING ? Direction.UP
                    : state.getValue(BlockStateProperties.HORIZONTAL_FACING).getOpposite();
        }
        Block block = state.getBlock();
        if (block instanceof WallTorchBlock || block instanceof LadderBlock || block instanceof WallSignBlock
                || block instanceof WallBannerBlock) {
            return state.getValue(BlockStateProperties.HORIZONTAL_FACING).getOpposite();
        }
        if (state.hasProperty(BlockStateProperties.HANGING)) {
            return state.getValue(BlockStateProperties.HANGING) ? Direction.UP : Direction.DOWN;
        }
        if (state.hasProperty(BlockStateProperties.BED_PART)) {
            return null; // cama nao precisa de apoio
        }
        // demais blocos que o pistao destroi (tocha, trilho, botao, porta) se apoiam embaixo
        return state.getPistonPushReaction() == PushReaction.DESTROY ? Direction.DOWN : null;
    }

    public static BlockPos toBlockPos(GridPos p) {
        return new BlockPos(p.x(), p.y(), p.z());
    }

    public static GridPos toGridPos(BlockPos p) {
        return new GridPos(p.getX(), p.getY(), p.getZ());
    }

    public static Direction toDirection(Face f) {
        return switch (f) {
            case DOWN -> Direction.DOWN;
            case UP -> Direction.UP;
            case NORTH -> Direction.NORTH;
            case SOUTH -> Direction.SOUTH;
            case WEST -> Direction.WEST;
            case EAST -> Direction.EAST;
        };
    }

    public static Face toFace(Direction d) {
        return switch (d) {
            case DOWN -> Face.DOWN;
            case UP -> Face.UP;
            case NORTH -> Face.NORTH;
            case SOUTH -> Face.SOUTH;
            case WEST -> Face.WEST;
            case EAST -> Face.EAST;
        };
    }
}

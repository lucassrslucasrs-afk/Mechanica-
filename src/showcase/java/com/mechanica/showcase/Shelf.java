package com.mechanica.showcase;

import com.mechanica.registry.ModBlocks;
import com.mechanica.structures.minecraft.AssembledEngineBlock;
import com.mechanica.structures.minecraft.WheelBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** Os tamanhos de roda e de motor, lado a lado. */
final class Shelf {
    static final int X = -74;
    static final int Z = 90;
    private static final int GROUND = -60;

    private Shelf() {}

    private static void put(ServerLevel level, int x, int up, int z, BlockState state) {
        level.setBlock(new BlockPos(X + x, GROUND + up, Z + z), state, Block.UPDATE_ALL);
    }

    static void build(ServerLevel level) {
        for (int i = 0; i < 3; i++) {
            BlockState wheel = ModBlocks.VEHICLE_WHEEL.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH);
            put(level, 4 * i, 2, 0, wheel.setValue(WheelBlock.TIRE, i).setValue(WheelBlock.SPRING, i));
            put(level, 4 * i, 2, 4, wheel.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH).setValue(WheelBlock.TIRE, i).setValue(WheelBlock.SPRING, i));
        }
        int x = 1;
        put(level, -1, 0, 8, Blocks.SMOOTH_STONE.defaultBlockState());
        put(level, -1, 1, 8, ModBlocks.ENGINE_BLOCK.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH).setValue(AssembledEngineBlock.PARTS, 5));
        for (Block engine : new Block[] {ModBlocks.COMPACT_ENGINE.get(), ModBlocks.VEHICLE_ENGINE.get(), ModBlocks.HEAVY_ENGINE.get()}) {
            put(level, x, 0, 8, Blocks.SMOOTH_STONE.defaultBlockState());
            put(level, x, 1, 8, engine.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH));
            x += 2;
        }
    }
}

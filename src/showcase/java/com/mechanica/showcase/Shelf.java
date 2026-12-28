package com.mechanica.showcase;

import com.mechanica.registry.ModBlocks;
import com.mechanica.structures.minecraft.AssembledEngineBlock;
import com.mechanica.structures.minecraft.ChassisBlock;
import com.mechanica.structures.minecraft.ModularChassisBlock;
import com.mechanica.structures.minecraft.WheelBlock;
import com.mechanica.structures.minecraft.SuspensionBlock;
import com.mechanica.structures.vehicle.SuspensionKind;
import com.mechanica.registry.ModItems;
import com.mechanica.structures.vehicle.Brake;
import com.mechanica.structures.vehicle.Tire;
import com.mechanica.structures.vehicle.TrackRole;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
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
    static final int PARTS_X = -150;
    private static final int GROUND = -60;

    private Shelf() {}

    private static void put(ServerLevel level, int x, int up, int z, BlockState state) {
        level.setBlock(new BlockPos(X + x, GROUND + up, Z + z), state, Block.UPDATE_ALL);
    }

    /** Todos os pneus em duas fileiras, e os chassis, inteiros e tortos. */
    static void parts(ServerLevel level, ServerPlayer player) {
        int n = 0;
        List<Block> boxes = new ArrayList<>();
        ModBlocks.GEARBOXES.values().forEach(b -> boxes.add(b.get()));
        ModBlocks.GEAR_CASES.values().forEach(b -> boxes.add(b.get()));
        ModBlocks.DIFFERENTIALS.values().forEach(b -> boxes.add(b.get()));
        boxes.add(ModBlocks.STEERING_BOX.get());
        boxes.add(ModBlocks.STEERING_SHAFT.get());
        boxes.add(ModBlocks.TIE_ROD_END.get());
        for (Block b : boxes) {
            level.setBlock(new BlockPos(PARTS_X + 2 * n++, GROUND, Z + 34), b.defaultBlockState(), Block.UPDATE_ALL);
        }
        for (Brake b : Brake.values()) { // vistos pelo lado do veiculo
            BlockPos pos = new BlockPos(PARTS_X + 2 * b.ordinal(), GROUND + 1, Z + 46);
            level.setBlock(pos, ModBlocks.VEHICLE_WHEEL.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH), Block.UPDATE_ALL);
            level.getBlockState(pos).useItemOn(new ItemStack(ModItems.BRAKES.get(b).get()), level, player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
        }
        for (Tire t : Tire.TRACKS) { // tres por fileira, vistas de fora
            int k = Tire.TRACKS.indexOf(t);
            TrackRole[] roles = {TrackRole.TENSIONER, k % 2 == 0 ? TrackRole.ROLLER : TrackRole.SPRUNG_ROLLER, k % 3 == 1 ? TrackRole.IDLER : TrackRole.SPROCKET};
            BlockPos pos = null;
            for (int r = 0; r < roles.length; r++) {
                pos = new BlockPos(PARTS_X + 5 * (k % 3) + r, GROUND + 1 + 3 * (k / 3), Z + 60);
                level.setBlock(pos, ModBlocks.TRACK_WHEELS.get(roles[r]).get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH), Block.UPDATE_ALL);
            }
            level.getBlockState(pos).useItemOn(new ItemStack(ModItems.TRACKS.get(t).get()), level, player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
        }
        for (TrackRole r : TrackRole.values()) { // sem esteira, vistas pelo lado do veiculo
            level.setBlock(new BlockPos(PARTS_X + 2 * r.ordinal(), GROUND + 1, Z + 74), ModBlocks.TRACK_WHEELS.get(r).get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH), Block.UPDATE_ALL);
        }
        level.setBlock(new BlockPos(PARTS_X + 12, GROUND + 1, Z + 74), ModBlocks.TRACK_FRAME.get().defaultBlockState(), Block.UPDATE_ALL);
        int i = 0;
        for (Tire t : Tire.TIRES) {
            if (!t.isPlain()) {
                level.setBlock(new BlockPos(PARTS_X + 5 * (i % 8), GROUND + 2 + 5 * (i / 8), Z), ModBlocks.VEHICLE_WHEEL.get().defaultBlockState()
                        .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH).setValue(WheelBlock.TIRE, t.ordinal()), Block.UPDATE_ALL);
                i++;
            }
        }
        for (SuspensionKind k : SuspensionKind.values()) { // vistas pelo lado do veiculo
            SuspensionBlock hub = ModBlocks.SUSPENSIONS.get(k).get();
            level.setBlock(new BlockPos(PARTS_X + 2 * k.ordinal(), GROUND + 1, Z + 20), hub.with(hub.defaultBlockState(), k.springs().isEmpty() ? null : k.springs().get(k.ordinal() % k.springs().size()), true)
                    .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH), Block.UPDATE_ALL);
        }
        level.setBlock(new BlockPos(PARTS_X + 16, GROUND, Z + 20), ModBlocks.AIR_COMPRESSOR.get().defaultBlockState(), Block.UPDATE_ALL);
        int x = 0;
        for (Block b : new Block[] {ModBlocks.VEHICLE_FRAME.get(), ModBlocks.MEDIUM_CHASSIS.get(), ModBlocks.HEAVY_CHASSIS.get(), ModBlocks.REINFORCED_CHASSIS.get(), ModBlocks.INDUSTRIAL_CHASSIS.get()}) {
            for (int bent = 0; bent < 2; bent++) {
                level.setBlock(new BlockPos(PARTS_X + x, GROUND + 2 * bent, Z - 20), b.defaultBlockState().setValue(ChassisBlock.BENT, bent == 1), Block.UPDATE_ALL);
            }
            x += 2;
        }
        for (int plates = 0; plates < 3; plates++) {
            for (int[] at : new int[][] {{0, 0}, {1, 0}, {2, 0}, {2, 1}, {0, 1}, {0, 2}, {1, 2}, {2, 2}}) {
                BlockPos pos = new BlockPos(PARTS_X + x + at[0], GROUND + at[1], Z - 20);
                level.setBlock(pos, Block.updateFromNeighbourShapes(ModBlocks.MODULAR_CHASSIS.get().defaultBlockState().setValue(ModularChassisBlock.PLATES, plates), level, pos), Block.UPDATE_ALL);
            }
            x += 4;
        }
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

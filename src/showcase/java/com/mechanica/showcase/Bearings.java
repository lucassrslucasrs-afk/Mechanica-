package com.mechanica.showcase;

import com.mechanica.industrial.minecraft.CardanBlock;
import com.mechanica.registry.ModBlocks;
import com.mechanica.registry.ModItems;
import com.mechanica.structures.minecraft.MountBlock;
import com.mechanica.structures.minecraft.MountBlockEntity;
import com.mechanica.structures.minecraft.SwivelBearingBlock;
import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Moinho, porta e ponte levadica em mancais; elevador e portao em pistoes. Cada um com o seu motor. */
final class Bearings {
    /** Canto da cena. */
    static final int X = 60;
    private static final int SAIL = 6;
    private static final int MILL_HEIGHT = 8;

    private final BlockPos mill;
    private final BlockPos door;
    private final BlockPos bridge;
    private final BlockPos lift;
    private final BlockPos gate;

    Bearings(int ground) {
        mill = new BlockPos(X, ground + MILL_HEIGHT, 0);
        door = new BlockPos(X + 14, ground + 1, 0);
        bridge = new BlockPos(X + 28, ground + 1, 0);
        lift = new BlockPos(X + 2, ground, 40);
        gate = new BlockPos(X + 14, ground + 1, 40);
    }

    private static void set(ServerLevel level, BlockPos p, Block block) {
        level.setBlock(p, block.defaultBlockState(), Block.UPDATE_ALL);
    }

    private static void fill(ServerLevel level, BlockPos a, BlockPos b, Block block) {
        BlockPos.betweenClosed(a, b).forEach(p -> set(level, p, block));
    }

    private static void shaft(ServerLevel level, BlockPos p, Direction.Axis axis) {
        level.setBlock(p, ModBlocks.SHAFT.get().defaultBlockState().setValue(BlockStateProperties.AXIS, axis), Block.UPDATE_ALL);
    }

    private static void bearing(ServerLevel level, BlockPos p, Direction front) {
        level.setBlock(p, ModBlocks.SWIVEL_BEARING.get().defaultBlockState().setValue(SwivelBearingBlock.FACING, front), Block.UPDATE_ALL);
    }

    private static void engine(ServerLevel level, ServerPlayer player, BlockPos p, Direction front) {
        level.setBlock(p, ModBlocks.FUEL_ENGINE.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, front), Block.UPDATE_ALL);
        use(level, player, p, new ItemStack(Items.COAL, 64));
    }

    private static void use(ServerLevel level, ServerPlayer player, BlockPos p, ItemStack held) {
        player.setItemInHand(InteractionHand.MAIN_HAND, held);
        BlockState state = level.getBlockState(p);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(p), Direction.SOUTH, p, false);
        if (held.isEmpty()) {
            state.useWithoutItem(level, player, hit);
        } else {
            state.useItemOn(held, level, player, InteractionHand.MAIN_HAND, hit);
        }
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
    }

    /** Cola tudo dentro de uma caixa, com os mesmos dois cliques do jogador. */
    private static void glue(ServerLevel level, ServerPlayer player, BlockPos a, BlockPos b) {
        ItemStack glue = new ItemStack(ModItems.STRONG_GLUE.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, glue);
        for (BlockPos p : new BlockPos[] {a, b}) {
            glue.onItemUseFirst(new UseOnContext(level, player, InteractionHand.MAIN_HAND, glue, new BlockHitResult(Vec3.atCenterOf(p), Direction.UP, p, false)));
        }
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
    }

    void build(ServerLevel level, ServerPlayer player) {
        player.setGameMode(GameType.CREATIVE);
        windmill(level, player);
        door(level, player);
        bridge(level, player);
        lift(level, player);
        gate(level, player);
    }

    private void windmill(ServerLevel level, ServerPlayer player) {
        fill(level, mill.offset(-1, -MILL_HEIGHT, -3), mill.offset(1, 1, -1), Blocks.BRICKS);
        fill(level, mill.offset(-2, 2, -4), mill.offset(2, 2, -1), Blocks.SPRUCE_PLANKS);
        bearing(level, mill.north(), Direction.SOUTH);
        shaft(level, mill.north(2), Direction.Axis.Z);
        engine(level, player, mill.north(3), Direction.NORTH);
        set(level, mill, Blocks.OAK_LOG);
        // quatro pas: a vara e o pano do mesmo lado de cada uma
        for (int i = 1; i <= SAIL; i++) {
            for (int[] arm : new int[][] {{i, 0, i, 1}, {0, i, -1, i}, {-i, 0, -i, -1}, {0, -i, 1, -i}}) {
                set(level, mill.offset(arm[0], arm[1], 0), Blocks.OAK_PLANKS);
                if (i > 1) {
                    set(level, mill.offset(arm[2], arm[3], 0), Blocks.WHITE_WOOL);
                }
            }
        }
        for (BlockPos p : new BlockPos[] {mill.above(SAIL), mill.east(SAIL), mill.below(SAIL)}) {
            glue(level, player, mill.west(SAIL), p); // cada caixa pega um pedaco da cruz
        }
        glue(level, player, mill.offset(-SAIL, -SAIL, 0), mill.offset(1, -SAIL, 0));
        glue(level, player, mill.above(SAIL), mill.east(SAIL));
        glue(level, player, mill.below(SAIL), mill.east(SAIL));
        glue(level, player, mill.above(SAIL), mill.offset(-SAIL, -1, 0));
        glue(level, player, mill.below(SAIL), mill.offset(SAIL, 1, 0));
    }

    /** O eixo entra deitado e um cardan o leva para cima. */
    private void door(ServerLevel level, ServerPlayer player) {
        engine(level, player, door.offset(-1, -1, 0), Direction.WEST);
        level.setBlock(door.below(), ModBlocks.CARDAN.get().defaultBlockState().setValue(CardanBlock.FACING, Direction.WEST).setValue(CardanBlock.TURN, CardanBlock.Turn.UP), Block.UPDATE_ALL);
        bearing(level, door, Direction.UP);
        fill(level, door.offset(1, -1, 0), door.offset(4, 0, 0), Blocks.STONE_BRICKS);
        fill(level, door.offset(4, 1, 0), door.offset(5, 5, 0), Blocks.STONE_BRICKS);
        fill(level, door.offset(-2, 1, 0), door.offset(-2, 5, 0), Blocks.STONE_BRICKS);
        fill(level, door.above(), door.offset(3, 4, 0), Blocks.SPRUCE_PLANKS);
        fill(level, door.offset(0, 2, 0), door.offset(3, 2, 0), Blocks.CUT_COPPER);
        glue(level, player, door.above(), door.offset(3, 4, 0));
    }

    /** Com contrapeso do outro lado do eixo, para o motor quase nao fazer forca. */
    private void bridge(ServerLevel level, ServerPlayer player) {
        engine(level, player, bridge.west(2), Direction.WEST);
        fill(level, bridge.offset(-2, -1, 0), bridge.below(), Blocks.STONE_BRICKS);
        shaft(level, bridge.west(), Direction.Axis.X);
        bearing(level, bridge, Direction.EAST);
        fill(level, bridge.offset(1, 0, -6), bridge.offset(3, 0, 0), Blocks.OAK_PLANKS);
        fill(level, bridge.offset(1, 0, 1), bridge.offset(3, 0, 1), Blocks.IRON_BLOCK);
        glue(level, player, bridge.offset(1, 0, -6), bridge.offset(3, 0, 1));
    }

    private static void piston(ServerLevel level, BlockPos p, Direction front) {
        level.setBlock(p, ModBlocks.SCREW_PISTON.get().defaultBlockState().setValue(MountBlock.FACING, front), Block.UPDATE_ALL);
    }

    /** Pistao no chao, com o eixo por baixo da terra, uma plataforma e uma vaca em cima; ao lado, um andar para chegar. */
    private void lift(ServerLevel level, ServerPlayer player) {
        engine(level, player, lift.offset(-1, -1, 0), Direction.WEST);
        level.setBlock(lift.below(), ModBlocks.CARDAN.get().defaultBlockState().setValue(CardanBlock.FACING, Direction.WEST).setValue(CardanBlock.TURN, CardanBlock.Turn.UP), Block.UPDATE_ALL);
        piston(level, lift, Direction.UP);
        fill(level, lift.offset(-1, 1, -1), lift.offset(1, 1, 1), Blocks.OAK_PLANKS);
        fill(level, lift.offset(-1, 1, -1), lift.offset(1, 1, -1), Blocks.CUT_COPPER);
        glue(level, player, lift.offset(-1, 1, -1), lift.offset(1, 1, 1));
        fill(level, lift.offset(-2, 0, -4), lift.offset(2, 5, -2), Blocks.STONE_BRICKS);
        Cow cow = EntityType.COW.create(level);
        cow.moveTo(lift.getX() + 0.5, lift.getY() + 2.0, lift.getZ() + 0.5, 0.0F, 0.0F);
        cow.removeFreeWill(); // parada, mas com gravidade
        level.addFreshEntity(cow);
    }

    /** Portao de correr: o pistao o puxa para dentro da parede. */
    private void gate(ServerLevel level, ServerPlayer player) {
        engine(level, player, gate.west(2), Direction.WEST);
        shaft(level, gate.west(), Direction.Axis.X);
        piston(level, gate, Direction.EAST);
        fill(level, gate.offset(-2, -1, 0), gate.offset(8, -1, 0), Blocks.STONE_BRICKS);
        fill(level, gate.offset(5, 0, 1), gate.offset(5, 3, 1), Blocks.STONE_BRICKS);
        fill(level, gate.offset(9, -1, 0), gate.offset(9, 3, 1), Blocks.STONE_BRICKS);
        fill(level, gate.offset(1, 0, 0), gate.offset(4, 2, 0), Blocks.SPRUCE_PLANKS);
        fill(level, gate.offset(1, 1, 0), gate.offset(4, 1, 0), Blocks.IRON_BLOCK);
        glue(level, player, gate.offset(1, 0, 0), gate.offset(4, 2, 0));
    }

    /** O clique que comeca cada foto. */
    void prepare(String shot, ServerLevel level, ServerPlayer player) {
        BlockPos p = switch (shot) {
            case "moinho" -> mill.north();
            case "porta", "porta_volta" -> door;
            case "ponte" -> bridge;
            case "elevador" -> lift;
            case "portao" -> gate;
            default -> null;
        };
        if (shot.equals("elevador_desce")) {
            set(level, lift.south(), Blocks.REDSTONE_BLOCK); // inverte o sentido
        } else if (shot.equals("portao_volta")) {
            set(level, gate.above(), Blocks.REDSTONE_BLOCK);
        }
        if (p == null) {
            return;
        }
        player.setGameMode(GameType.CREATIVE);
        if (shot.equals("porta") || shot.equals("ponte")) {
            player.setShiftKeyDown(true);
            use(level, player, p, ItemStack.EMPTY); // ate um quarto de volta
            player.setShiftKeyDown(false);
        }
        use(level, player, p, ItemStack.EMPTY);
        report(level);
    }

    void report(ServerLevel level) {
        for (BlockPos p : new BlockPos[] {mill.north(), door, bridge, lift, gate}) {
            if (level.getBlockEntity(p) instanceof MountBlockEntity b) {
                LogUtils.getLogger().info("[vitrine] mancal: {} / eixo {} rad/s, {}", b.report().getString(), b.shaftRate(), b.shaftState().status());
            }
        }
    }
}

package com.mechanica.showcase;

import com.mechanica.client.delivery.ContractScreen;
import com.mechanica.registry.ModBlocks;
import com.mechanica.world.delivery.BoardView;
import com.mechanica.world.delivery.Contract;
import com.mechanica.world.delivery.ContractMaker;
import com.mechanica.world.delivery.DeliveryNetwork;
import com.mechanica.world.delivery.FreightCrateBlock;
import com.mechanica.world.delivery.Ledger;
import com.mechanica.world.delivery.LodeKind;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.BiConsumer;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** Quadro de contratos com pedidos de exemplo, os caixotes e uma jazida. */
final class Freight {
    private static final int GROUND = -60;
    private static final int X = -74;
    private static final int Z = 20;

    private final BiConsumer<Minecraft, String> camera;
    private int tick;

    Freight(BiConsumer<Minecraft, String> camera) {
        this.camera = camera;
    }

    private static void build(ServerLevel level, ServerPlayer player) {
        player.setGameMode(GameType.SPECTATOR);
        level.setBlock(new BlockPos(X, GROUND, Z), ModBlocks.CONTRACT_BOARD.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH), Block.UPDATE_ALL);
        for (int i = 0; i < 4; i++) {
            level.setBlock(new BlockPos(X + 2 + i, GROUND, Z), ModBlocks.FREIGHT_CRATE.get().defaultBlockState().setValue(FreightCrateBlock.LOAD, i), Block.UPDATE_ALL);
        }
        level.getServer().getCommands().performPrefixedCommand(level.getServer().createCommandSourceStack().withPermission(4), "place structure mechanica:iron_lode " + (X - 24) + " " + GROUND + " " + (Z - 10));
        player.connection.teleport(X + 2.0, GROUND, Z + 4.5, 180.0F, 14.0F);
    }

    /** Vai ate o rochedo, onde quer que ele tenha caido. */
    private static void visit(ServerLevel level, ServerPlayer player) {
        for (BlockPos p : BlockPos.betweenClosed(X - 60, GROUND, Z - 50, X + 10, GROUND + 6, Z + 30)) {
            if (level.getBlockState(p).is(ModBlocks.IRON_LODE.get())) {
                player.connection.teleport(p.getX() + 1.0, GROUND + 3.0, p.getZ() + 9.0, 180.0F, 22.0F);
                return;
            }
        }
    }

    private static Contract village(int level, int seed, int x, int z) {
        return ContractMaker.village("vitrine", seed, level, null, "minecraft:overworld", x, z);
    }

    private static void open(Minecraft game, int level, int seed) {
        List<Contract> offers = new ArrayList<>(List.of(village(level, seed, 640, -410), village(level, seed + 1, -920, 300),
                ContractMaker.lode("vitrine", seed, level, LodeKind.IRON, "minecraft:overworld", X, Z)));
        List<Ledger.Entry> active = level == 0 ? List.of() : List.of(new Ledger.Entry(village(level, seed + 5, 1200, 90), 1));
        ContractScreen.receive(new DeliveryNetwork.View(new BlockPos(X, GROUND, Z), new BoardView(level, 3, offers, active, Optional.of(new BlockPos(-600, 70, 210)))));
        game.options.hideGui = true;
    }

    /** Um tick; falso quando acabou. */
    boolean run(Minecraft game) {
        game.options.setCameraType(CameraType.FIRST_PERSON);
        switch (++tick) {
            case 1 -> game.getSingleplayerServer().execute(() -> build(game.getSingleplayerServer().overworld(), game.getSingleplayerServer().getPlayerList().getPlayers().get(0)));
            case 60 -> camera.accept(game, "quadro_00");
            case 62 -> open(game, 0, 1);
            case 70 -> camera.accept(game, "contratos_00");
            case 72 -> open(game, 6, 4);
            case 80 -> camera.accept(game, "contratos_01");
            case 82 -> {
                game.setScreen(null);
                game.getSingleplayerServer().execute(() -> visit(game.getSingleplayerServer().overworld(), game.getSingleplayerServer().getPlayerList().getPlayers().get(0)));
            }
            case 150 -> camera.accept(game, "jazida_00");
            default -> { }
        }
        return tick < 152;
    }
}

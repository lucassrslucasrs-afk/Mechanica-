package com.mechanica.showcase;

import com.mechanica.structures.entity.StructureEntity;
import com.mechanica.structures.minecraft.StructureManager;
import com.mechanica.structures.selection.GridPos;
import com.mojang.logging.LogUtils;
import java.util.function.BiConsumer;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.GenericMessageScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import org.joml.Vector3d;

/** Sai do mundo com estruturas soltas, volta, confere que esta tudo la e prende uma delas clicando no nucleo, como um jogador. */
final class ComeBack {
    private enum Stage {
        RESTING,
        LEAVING,
        TITLE,
        LOADING,
        BACK
    }

    private static final int PATIENCE = 1200;
    private static final int LOOK = 100;

    private final BiConsumer<Minecraft, String> camera;
    private Stage stage = Stage.RESTING;
    private int ticks;
    private volatile String before;

    ComeBack(BiConsumer<Minecraft, String> camera) {
        this.camera = camera;
    }

    private void next(Stage s) {
        stage = s;
        ticks = 0;
    }

    void run(Minecraft game) {
        ticks++;
        switch (stage) {
            case RESTING -> {
                if (ticks == 1) {
                    game.getSingleplayerServer().execute(() -> player(game).stopRiding());
                    game.getSingleplayerServer().execute(() -> approach(game));
                    game.getSingleplayerServer().execute(() -> LogUtils.getLogger().info("[vitrine] projeto antes de sair: {}", project(game, true)));
                } else if (ticks > LOOK) {
                    game.getSingleplayerServer().execute(() -> before = describe(game));
                    next(Stage.LEAVING);
                }
            }
            case LEAVING -> {
                if (before != null) {
                    LogUtils.getLogger().info("[vitrine] antes de sair: {}", before);
                    game.level.disconnect();
                    game.disconnect(new GenericMessageScreen(Component.literal("Salvando")));
                    game.setScreen(new TitleScreen());
                    next(Stage.TITLE);
                }
            }
            case TITLE -> {
                if (ticks > LOOK / 2) {
                    game.createWorldOpenFlows().openWorld("vitrine", () -> LogUtils.getLogger().error("[vitrine] o mundo nao abriu"));
                    next(Stage.LOADING);
                }
            }
            case LOADING -> {
                if (game.player != null && game.level != null && game.getSingleplayerServer() != null) {
                    next(Stage.BACK);
                } else if (ticks > PATIENCE) {
                    LogUtils.getLogger().error("[vitrine] nao voltou ao mundo: {}", game.screen);
                    game.stop();
                }
            }
            case BACK -> {
                game.options.hideGui = true;
                if (game.screen != null) {
                    game.setScreen(null);
                }
                if (ticks == 2) {
                    game.getSingleplayerServer().execute(() -> LogUtils.getLogger().info("[vitrine] ao voltar:    {}", describe(game)));
                    game.getSingleplayerServer().execute(() -> LogUtils.getLogger().info("[vitrine] projeto ao voltar: {}", project(game, false)));
                } else if (ticks == LOOK) {
                    game.getSingleplayerServer().execute(() -> approach(game));
                } else if (ticks == 2 * LOOK) {
                    camera.accept(game, "volta_00");
                } else if (ticks == 2 * LOOK + 5 || ticks == 3 * LOOK) { // tombado, o primeiro clique so o poe de pe
                    KeyMapping.click(game.options.keyUse.getKey());
                } else if (ticks == 3 * LOOK - 5) {
                    game.getSingleplayerServer().execute(() -> approach(game));
                } else if (ticks == 4 * LOOK) {
                    camera.accept(game, "volta_01");
                    game.getSingleplayerServer().execute(() -> LogUtils.getLogger().info("[vitrine] mais tarde:   {}", describe(game)));
                } else if (ticks > 4 * LOOK + 5) {
                    game.stop();
                }
            }
        }
    }

    /** Perto do nucleo solto, olhando para ele. */
    private static void approach(Minecraft game) {
        for (var e : level(game).getAllEntities()) {
            if (e instanceof StructureEntity s && !s.cores().isEmpty() && s.replica() != null) {
                GridPos c = s.cores().get(0);
                Vector3d core = s.replica().current().toWorld(new Vector3d(c.x() + 0.5, c.y() + 0.5, c.z() + 0.5), new Vector3d());
                ServerPlayer player = player(game);
                player.setGameMode(GameType.SPECTATOR); // atravessa paredes para chegar; volta ao criativo ja voando
                player.setGameMode(GameType.CREATIVE);
                player.getAbilities().flying = true;
                player.onUpdateAbilities();
                player.connection.teleport(core.x, core.y - player.getEyeHeight() + 1.5, core.z + 3.2, 180.0F, 25.0F);
                return;
            }
        }
    }

    private static ServerLevel level(Minecraft game) {
        return game.getSingleplayerServer().overworld();
    }

    private static ServerPlayer player(Minecraft game) {
        return game.getSingleplayerServer().getPlayerList().getPlayers().get(0);
    }

    /** A oficina ao lado do caminhao enfeitado: salva ele como projeto, ou conta o que achou salvo. */
    private static String project(Minecraft game, boolean save) {
        ServerLevel level = level(game);
        net.minecraft.core.BlockPos shop = new net.minecraft.core.BlockPos(-240, -60, 27);
        for (int dx = -3; dx <= 3; dx++) { // longe do jogador: carrega a oficina, o caminhao e o que esta em volta
            for (int dz = -3; dz <= 3; dz++) {
                level.getChunk((shop.getX() >> 4) + dx, ((shop.getZ() + 6) >> 4) + dz);
            }
        }
        if (!level.getBlockState(shop).is(com.mechanica.registry.ModBlocks.VEHICLE_WORKSHOP.get())) {
            return "sem oficina";
        }
        com.mechanica.structures.minecraft.WorkshopNetwork.Action action = save ? com.mechanica.structures.minecraft.WorkshopNetwork.Action.SAVE : com.mechanica.structures.minecraft.WorkshopNetwork.Action.SHOW;
        com.mechanica.structures.minecraft.WorkshopView v = com.mechanica.structures.minecraft.Workshop.ask(level, shop, player(game),
                new com.mechanica.structures.minecraft.WorkshopNetwork.Request(shop, action, com.mechanica.structures.minecraft.WorkshopNetwork.NONE, net.minecraft.core.BlockPos.ZERO, 0, "volta ao mundo"));
        return v.message().getString() + " / " + v.projects().stream().filter(e -> !e.builtIn()).map(e -> e.name() + " " + e.blocks() + " blocos").toList();
    }

    /** Oleo dos reservatorios e o que ha nas cacambas, como guardado nos blocos. */
    private static String oil(com.mechanica.structures.recovery.StructureRecord<com.mechanica.structures.minecraft.BlockSnapshot> r) {
        StringBuilder out = new StringBuilder();
        r.structure().parts().values().forEach(p -> {
            net.minecraft.nbt.CompoundTag t = p.block().data();
            String id = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(p.block().state().getBlock()).getPath();
            if (t != null && id.equals("hydraulic_reservoir")) {
                out.append(String.format(" oleo %.3f sujo %.3f", t.getDouble("oil"), t.getDouble("oil_dirt")));
            } else if (t != null && id.startsWith("track_")) {
                out.append(id.equals("track_sprocket") ? String.format(" esteira %s", t.getAllKeys()) : "");
            }
        });
        return out.toString();
    }

    private String describe(Minecraft game) {
        ServerLevel level = level(game);
        StringBuilder out = new StringBuilder();
        StructureManager.get(level).records().forEach((id, r) -> out.append(String.format(" / solto %s: %d blocos, %.0f kg em %.0f %.0f %.0f", id.toString().substring(0, 4),
                r.structure().parts().size(), r.structure().massKg(), r.state().position().x, r.state().position().y, r.state().position().z))
                .append(StructureManager.get(level).bends(id).length == 0 ? "" : " juntas " + java.util.Arrays.toString(StructureManager.get(level).bends(id)) + oil(r))
                .append(r.mount() == null ? "" : " presa em " + r.mount().anchor() + String.format(" a %.2f", r.mount().value())));
        int seen = 0;
        for (var e : level.getAllEntities()) {
            seen += e instanceof StructureEntity ? 1 : 0;
        }
        return out.append(" / entidades ").append(seen).toString();
    }
}

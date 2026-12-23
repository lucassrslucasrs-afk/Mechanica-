package com.mechanica.showcase;

import com.mechanica.industrial.minecraft.CraneBlockEntity;
import com.mechanica.industrial.minecraft.Operable;
import com.mechanica.structures.entity.StructureEntity;
import com.mechanica.structures.minecraft.StructureManager;
import com.mojang.logging.LogUtils;
import java.util.function.BiConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.GenericMessageScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** Sai do mundo com uma carga pendurada e veiculos montados, volta, e confere que esta tudo la. */
final class ComeBack {
    private enum Stage {
        LIFTING,
        LEAVING,
        TITLE,
        LOADING,
        BACK
    }

    private static final int PATIENCE = 1200;
    private static final int LOOK = 100;

    private final BlockPos crane;
    private final Runnable visit;
    private final BiConsumer<Minecraft, String> camera;
    private Stage stage = Stage.LIFTING;
    private int ticks;
    private volatile boolean hanging;
    private volatile String before;

    ComeBack(BlockPos crane, Runnable visit, BiConsumer<Minecraft, String> camera) {
        this.crane = crane;
        this.visit = visit;
        this.camera = camera;
    }

    private void next(Stage s) {
        stage = s;
        ticks = 0;
    }

    void run(Minecraft game) {
        ticks++;
        switch (stage) {
            case LIFTING -> {
                if (ticks == 1) {
                    game.getSingleplayerServer().execute(() -> player(game).stopRiding());
                    visit.run();
                }
                game.getSingleplayerServer().execute(() -> hanging = level(game).getBlockEntity(crane) instanceof CraneBlockEntity c && c.cargoState() != null);
                if (hanging && ticks > LOOK || ticks > PATIENCE) {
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
                } else if (ticks == LOOK) {
                    camera.accept(game, "volta_00");
                } else if (ticks == 6 * LOOK) {
                    game.getSingleplayerServer().execute(() -> LogUtils.getLogger().info("[vitrine] mais tarde:   {}", describe(game)));
                } else if (ticks > 6 * LOOK + 5) {
                    camera.accept(game, "volta_01");
                    game.stop();
                }
            }
        }
    }

    private static ServerLevel level(Minecraft game) {
        return game.getSingleplayerServer().overworld();
    }

    private static ServerPlayer player(Minecraft game) {
        return game.getSingleplayerServer().getPlayerList().getPlayers().get(0);
    }

    private String describe(Minecraft game) {
        ServerLevel level = level(game);
        StringBuilder out = new StringBuilder();
        out.append(level.getBlockEntity(crane) instanceof Operable machine ? machine.report().getString() : "guindaste sumiu");
        StructureManager.get(level).records().forEach((id, r) -> out.append(String.format(" / veiculo %s: %d blocos, %.0f kg em %.0f %.0f %.0f", id.toString().substring(0, 4),
                r.structure().parts().size(), r.structure().massKg(), r.state().position().x, r.state().position().y, r.state().position().z)));
        int seen = 0;
        for (var e : level.getAllEntities()) {
            seen += e instanceof StructureEntity ? 1 : 0;
        }
        return out.append(" / entidades ").append(seen).toString();
    }
}

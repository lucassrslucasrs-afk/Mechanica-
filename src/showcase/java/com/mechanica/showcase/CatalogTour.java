package com.mechanica.showcase;

import com.mechanica.client.manual.CatalogLibrary;
import com.mechanica.client.manual.CatalogScreen;
import com.mechanica.progression.manual.CatalogPage;
import com.mojang.logging.LogUtils;
import java.util.List;
import java.util.function.BiConsumer;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

/** Folheia o catalogo, uma foto por passo. Com [catalogo:N] na mensagem do envio, so a etapa N. */
final class CatalogTour {
    private static final int SETTLE = 24;

    private final BiConsumer<Minecraft, String> camera;
    private final List<CatalogPage> pages;
    private int page;
    private int step;
    private int tick;

    CatalogTour(BiConsumer<Minecraft, String> camera, int stage) {
        this.camera = camera;
        this.pages = CatalogLibrary.pages().stream().filter(p -> stage == 0 || p.stage() == stage).toList();
        LogUtils.getLogger().info("[vitrine] catalogo: {} paginas de {}", pages.size(), CatalogLibrary.pages().size());
    }

    /** Um tick; falso quando acabou. */
    boolean run(Minecraft game) {
        if (page >= pages.size()) {
            game.setScreen(null);
            return false;
        }
        CatalogPage now = pages.get(page);
        if (tick++ == 0) {
            if (step == 0) {
                CatalogScreen.open(now.item());
            } else {
                game.screen.keyPressed(GLFW.GLFW_KEY_RIGHT, 0, 0);
            }
        }
        if (tick == SETTLE) {
            camera.accept(game, "catalogo_" + now.stage() + "_" + now.id().getPath() + "_" + (step + 1));
            tick = 0;
            if (++step >= now.lesson().steps().size()) {
                step = 0;
                page++;
            }
        }
        return true;
    }
}

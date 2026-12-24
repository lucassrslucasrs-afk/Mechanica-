package com.mechanica.showcase;

import com.mechanica.client.manual.ManualLibrary;
import com.mechanica.client.manual.ManualScreen;
import com.mechanica.progression.manual.Lesson;
import com.mojang.logging.LogUtils;
import java.util.List;
import java.util.Set;
import java.util.function.BiConsumer;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

/** Folheia o manual inteiro, uma foto por passo, e grava alguns em movimento. */
final class Tour {
    private static final int SETTLE = 34;
    private static final int FRAMES = 40;
    private static final int FRAME_TICKS = 2;
    /** Licao e passo gravados em sequencia. */
    private static final Set<String> FILMED = Set.of("gears_4", "bearing_3", "piston_3", "car_4", "core_4", "helicopter_4", "line_3", "deliveries_4");

    private final BiConsumer<Minecraft, String> camera;
    private int lesson;
    private int step;
    private int tick;

    Tour(BiConsumer<Minecraft, String> camera) {
        this.camera = camera;
    }

    /** Um tick; falso quando acabou. */
    boolean run(Minecraft game) {
        List<Lesson> all = ManualLibrary.lessons();
        if (lesson >= all.size()) {
            LogUtils.getLogger().info("[vitrine] manual: {} licoes", all.size());
            game.setScreen(null);
            return false;
        }
        Lesson now = all.get(lesson);
        if (tick++ == 0) {
            if (step == 0) {
                ManualScreen.open(now);
            } else {
                game.screen.keyPressed(GLFW.GLFW_KEY_RIGHT, 0, 0);
            }
        }
        String name = now.id().getPath() + "_" + (step + 1);
        if (tick < SETTLE) {
            return true;
        }
        int frame = (tick - SETTLE) / FRAME_TICKS;
        if ((tick - SETTLE) % FRAME_TICKS == 0) {
            camera.accept(game, "manual_" + name + String.format("_%02d", frame));
        }
        if (frame + 1 >= (FILMED.contains(name) ? FRAMES : 1)) {
            tick = 0;
            if (++step >= now.steps().size()) {
                step = 0;
                lesson++;
            }
        }
        return true;
    }
}

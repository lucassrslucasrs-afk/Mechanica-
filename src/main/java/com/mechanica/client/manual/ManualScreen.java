package com.mechanica.client.manual;

import com.mechanica.client.gui.PanelScreen;
import com.mechanica.progression.manual.Lesson;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

/** Manual: licoes a esquerda, cena do passo no meio e o texto embaixo. */
public final class ManualScreen extends PanelScreen {
    private static final int MAX_WIDTH = 400;
    private static final int MAX_HEIGHT = 240;
    private static final int MARGIN = 6;
    private static final int RULE = 21;
    private static final int CELL = 18;
    private static final int COLUMNS = 3;
    private static final int SIDEBAR = COLUMNS * CELL + 6;
    private static final int TEXT_LINES = 4;
    private static final int TEXT_LINE = 10;
    private static final int BUTTON_WIDTH = 62;
    private static final int BUTTON_HEIGHT = 16;
    /** Um quadro mais demorado que isto (s) nao faz a cena pular. */
    private static final double MAX_FRAME = 0.1;
    private static final double NANOS = 1.0e9;

    /** Onde quem joga parou. */
    private static SceneView last;

    private final Screen parent;
    private SceneView scene;
    private long previousFrame;
    private int wide;
    private int high;

    private ManualScreen(Screen parent, SceneView scene) {
        super(Component.translatable("item.mechanica.engineer_manual"), MAX_WIDTH, MAX_HEIGHT);
        this.parent = parent;
        this.scene = scene;
    }

    /** @param lesson nulo = onde parou */
    public static void open(Lesson lesson) {
        Minecraft game = Minecraft.getInstance();
        List<Lesson> all = ManualLibrary.lessons();
        if (all.isEmpty()) {
            return;
        }
        if (last == null || !all.contains(last.lesson()) || lesson != null && last.lesson() != lesson) {
            last = new SceneView(lesson == null ? all.get(0) : lesson, 0);
        }
        game.setScreen(new ManualScreen(game.screen, last));
    }

    @Override
    protected void init() {
        wide = Math.min(MAX_WIDTH, width - MARGIN);
        high = Math.min(MAX_HEIGHT, height - MARGIN);
        resizePanel(wide, high);
        int y = top() + high - PAD - BUTTON_HEIGHT;
        addRenderableWidget(Button.builder(Component.translatable("manual.mechanica.previous"), b -> turn(-1)).bounds(contentX(), y, BUTTON_WIDTH, BUTTON_HEIGHT).build());
        addRenderableWidget(Button.builder(Component.translatable("manual.mechanica.next"), b -> turn(1)).bounds(left() + wide - PAD - BUTTON_WIDTH, y, BUTTON_WIDTH, BUTTON_HEIGHT).build());
    }

    private int contentX() {
        return left() + PAD + SIDEBAR;
    }

    private int contentWidth() {
        return wide - 2 * PAD - SIDEBAR;
    }

    private int textTop() {
        return top() + high - PAD - BUTTON_HEIGHT - 4 - TEXT_LINES * TEXT_LINE;
    }

    private void show(Lesson lesson, int step) {
        scene = new SceneView(lesson, step);
        last = scene;
    }

    /** Passo seguinte ou anterior; no fim, passa para a licao vizinha. */
    private void turn(int way) {
        List<Lesson> all = ManualLibrary.lessons();
        int step = scene.step() + way;
        if (step >= 0 && step < scene.lesson().steps().size()) {
            scene.show(step);
            return;
        }
        int next = all.indexOf(scene.lesson()) + way;
        if (next >= 0 && next < all.size()) {
            show(all.get(next), way > 0 ? 0 : all.get(next).steps().size() - 1);
        }
    }

    // ---------- comandos ----------

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (key == GLFW.GLFW_KEY_RIGHT || key == GLFW.GLFW_KEY_LEFT) {
            turn(key == GLFW.GLFW_KEY_RIGHT ? 1 : -1);
            return true;
        }
        if (super.keyPressed(key, scan, modifiers)) {
            return true;
        }
        if (ManualAccess.KEY.matches(key, scan) || minecraft.options.keyInventory.matches(key, scan)) {
            onClose();
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        int pointed = pointed(x, y);
        if (pointed >= 0) {
            show(ManualLibrary.lessons().get(pointed), 0);
            return true;
        }
        return super.mouseClicked(x, y, button);
    }

    @Override
    public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        if (x >= contentX() && y >= top() + RULE && y < textTop()) {
            scene.drag(dx, dy);
            return true;
        }
        return super.mouseDragged(x, y, button, dx, dy);
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    /** Licao sob o mouse na lista, ou -1. */
    private int pointed(double x, double y) {
        int column = (int) Math.floor((x - left() - PAD) / CELL);
        int row = (int) Math.floor((y - top() - RULE - 4) / CELL);
        int index = row * COLUMNS + column;
        return column >= 0 && column < COLUMNS && row >= 0 && index < ManualLibrary.lessons().size() ? index : -1;
    }

    // ---------- desenho ----------

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(g, mouseX, mouseY, partialTick);
        frame(g, left(), top(), RULE);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        long now = System.nanoTime();
        double seconds = previousFrame == 0L ? 0.0 : Math.min(MAX_FRAME, (now - previousFrame) / NANOS);
        previousFrame = now;
        Lesson lesson = scene.lesson();
        text(g, Component.translatable(lesson.titleKey()), contentX(), top() + 9, contentWidth(), BRASS);
        text(g, title, left() + wide - PAD - font.width(title), top() + 9, SIDEBAR + contentWidth(), DIM);
        String page = scene.step() + 1 + " / " + lesson.steps().size();
        g.drawString(font, page, contentX() + (contentWidth() - font.width(page)) / 2, top() + high - PAD - BUTTON_HEIGHT + 4, DIM, false);
        int y = textTop();
        for (FormattedCharSequence line : font.split(Component.translatable(lesson.textKey(scene.step())), contentWidth())) {
            g.drawString(font, line, contentX(), y, TEXT, false);
            y += TEXT_LINE;
        }
        scene.render(g, contentX(), top() + RULE + 2, contentWidth(), textTop() - top() - RULE - 5, seconds);
        lessons(g, mouseX, mouseY);
    }

    private void lessons(GuiGraphics g, int mouseX, int mouseY) {
        List<Lesson> all = ManualLibrary.lessons();
        for (int i = 0; i < all.size(); i++) {
            int x = left() + PAD + i % COLUMNS * CELL;
            int y = top() + RULE + 4 + i / COLUMNS * CELL;
            if (all.get(i) == scene.lesson()) {
                g.fill(x, y, x + CELL, y + CELL, SELECTED);
            }
            g.renderItem(new ItemStack(all.get(i).icon()), x + 1, y + 1);
        }
        int pointed = pointed(mouseX, mouseY);
        if (pointed >= 0) {
            g.renderTooltip(font, Component.translatable(all.get(pointed).titleKey()), mouseX, mouseY);
        }
    }
}

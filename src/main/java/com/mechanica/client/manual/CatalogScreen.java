package com.mechanica.client.manual;

import com.mechanica.client.gui.PanelScreen;
import com.mechanica.progression.manual.CatalogPage;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

/** Catalogo: todos os itens a esquerda, por etapa; o escolhido em 3D, com o que faz e exemplos montados, a direita. */
public final class CatalogScreen extends PanelScreen {
    private static final int MAX_WIDTH = 440;
    private static final int MAX_HEIGHT = 260;
    private static final int MARGIN = 6;
    private static final int RULE = 21;
    private static final int LIST = 136;
    private static final int ROW = 17;
    private static final int SEARCH = 14;
    private static final int TEXT_LINES = 6;
    private static final int TEXT_LINE = 10;
    private static final int BUTTON_WIDTH = 62;
    private static final int BUTTON_HEIGHT = 16;
    private static final double MAX_FRAME = 0.1;
    private static final double NANOS = 1.0e9;

    /** Uma linha da lista: o nome de uma etapa, ou uma pagina. */
    private record Row(int stage, CatalogPage page) {}

    /** Onde quem joga parou, e o que buscava. */
    private static SceneView last;
    private static CatalogPage lastPage;
    private static String query = "";

    private final Screen parent;
    private CatalogPage page;
    private SceneView scene;
    private EditBox search;
    private List<Row> rows = List.of();
    private int first;
    private long previousFrame;
    private int wide;
    private int high;

    private CatalogScreen(Screen parent, CatalogPage page, SceneView scene) {
        super(Component.translatable("catalog.mechanica.title"), MAX_WIDTH, MAX_HEIGHT);
        this.parent = parent;
        this.page = page;
        this.scene = scene;
    }

    /** @param item nulo, ou sem pagina = onde parou */
    public static void open(Item item) {
        List<CatalogPage> all = CatalogLibrary.pages();
        if (all.isEmpty()) {
            return;
        }
        CatalogPage wanted = item == null ? null : CatalogLibrary.about(item);
        if (wanted == null) {
            wanted = lastPage != null && all.contains(lastPage) ? lastPage : all.get(0);
        }
        if (last == null || lastPage != wanted) {
            last = new SceneView(wanted.lesson(), 0, true);
            lastPage = wanted;
        }
        Minecraft game = Minecraft.getInstance();
        game.setScreen(new CatalogScreen(game.screen, wanted, last));
    }

    @Override
    protected void init() {
        wide = Math.min(MAX_WIDTH, width - MARGIN);
        high = Math.min(MAX_HEIGHT, height - MARGIN);
        resizePanel(wide, high);
        search = new EditBox(font, left() + PAD, top() + RULE + 2, LIST - 6, SEARCH, Component.translatable("catalog.mechanica.search"));
        search.setHint(Component.translatable("catalog.mechanica.search").withStyle(s -> s.withColor(DIM & 0xFFFFFF)));
        search.setValue(query);
        search.setResponder(s -> {
            query = s;
            filter();
            first = 0;
        });
        addRenderableWidget(search);
        int y = top() + high - PAD - BUTTON_HEIGHT;
        addRenderableWidget(Button.builder(Component.translatable("manual.mechanica.previous"), b -> turn(-1)).bounds(contentX(), y, BUTTON_WIDTH, BUTTON_HEIGHT).build());
        addRenderableWidget(Button.builder(Component.translatable("manual.mechanica.next"), b -> turn(1)).bounds(left() + wide - PAD - BUTTON_WIDTH, y, BUTTON_WIDTH, BUTTON_HEIGHT).build());
        addRenderableWidget(Button.builder(Component.translatable("catalog.mechanica.lessons"), b -> ManualScreen.open(ManualLibrary.about(page.item()))).bounds(left() + wide - PAD - BUTTON_WIDTH, top() + 3, BUTTON_WIDTH, 14).build());
        filter();
        reveal();
    }

    private static String plain(String s) {
        return Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT);
    }

    /** Refaz a lista com o que a busca pede. */
    private void filter() {
        String wanted = plain(query.strip());
        List<Row> out = new ArrayList<>();
        int stage = 0;
        for (CatalogPage p : CatalogLibrary.pages()) {
            if (!wanted.isEmpty() && !plain(p.item().getDescription().getString()).contains(wanted)) {
                continue;
            }
            if (p.stage() != stage) {
                stage = p.stage();
                out.add(new Row(stage, null));
            }
            out.add(new Row(stage, p));
        }
        rows = out;
    }

    private int contentX() {
        return left() + PAD + LIST;
    }

    private int contentWidth() {
        return wide - 2 * PAD - LIST;
    }

    private int listTop() {
        return top() + RULE + 4 + SEARCH;
    }

    private int visible() {
        return Math.max(1, (top() + high - PAD - listTop()) / ROW);
    }

    private int textTop() {
        return top() + high - PAD - BUTTON_HEIGHT - 4 - TEXT_LINES * TEXT_LINE;
    }

    private void scroll(int to) {
        first = Math.clamp(to, 0, Math.max(0, rows.size() - visible()));
    }

    private void reveal() {
        int at = -1;
        for (int i = 0; i < rows.size(); i++) {
            at = rows.get(i).page() == page ? i : at;
        }
        if (at >= 0) {
            scroll(at < first ? at - 1 : at >= first + visible() ? at - visible() + 1 : first);
        }
    }

    private void show(CatalogPage next, int step) {
        page = next;
        scene = new SceneView(next.lesson(), step, true);
        last = scene;
        lastPage = next;
        reveal();
    }

    /** Passo seguinte ou anterior; no fim, a pagina vizinha. */
    private void turn(int way) {
        int step = scene.step() + way;
        if (step >= 0 && step < page.lesson().steps().size()) {
            scene.show(step);
            return;
        }
        List<CatalogPage> all = rows.stream().map(Row::page).filter(p -> p != null).toList();
        int next = all.indexOf(page) + way;
        if (next >= 0 && next < all.size()) {
            show(all.get(next), way > 0 ? 0 : all.get(next).lesson().steps().size() - 1);
        }
    }

    // ---------- comandos ----------

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (search.isFocused()) {
            return super.keyPressed(key, scan, modifiers) || key != GLFW.GLFW_KEY_ESCAPE;
        }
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
        int i = pointed(x, y);
        if (i >= 0 && rows.get(i).page() != null) {
            show(rows.get(i).page(), 0);
            return true;
        }
        return super.mouseClicked(x, y, button);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double across, double along) {
        if (x < contentX()) {
            scroll(first - 2 * (int) Math.signum(along));
            return true;
        }
        return super.mouseScrolled(x, y, across, along);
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

    private int pointed(double x, double y) {
        int line = (int) Math.floor((y - listTop()) / ROW);
        int i = first + line;
        return x >= left() + PAD && x < contentX() - 4 && y >= listTop() && line < visible() && i < rows.size() ? i : -1;
    }

    // ---------- desenho ----------

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(g, mouseX, mouseY, partialTick);
        frame(g, left(), top(), RULE);
        g.fill(contentX() - 4, top() + RULE + 3, contentX() - 3, top() + high - PAD, BRASS);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        long now = System.nanoTime();
        double seconds = previousFrame == 0L ? 0.0 : Math.min(MAX_FRAME, (now - previousFrame) / NANOS);
        previousFrame = now;
        g.renderItem(new ItemStack(page.item()), contentX(), top() + 2);
        text(g, page.item().getDescription(), contentX() + 20, top() + 7, contentWidth() - 20 - BUTTON_WIDTH - 4, BRASS);
        text(g, title, left() + PAD, top() + 7, LIST - 8, DIM);
        String at = scene.step() + 1 + " / " + page.lesson().steps().size();
        g.drawString(font, at, contentX() + (contentWidth() - font.width(at)) / 2, top() + high - PAD - BUTTON_HEIGHT + 4, DIM, false);
        int y = textTop();
        for (FormattedCharSequence line : font.split(Component.translatable(page.textKey(scene.step())), contentWidth()).stream().limit(TEXT_LINES).toList()) {
            g.drawString(font, line, contentX(), y, TEXT, false);
            y += TEXT_LINE;
        }
        scene.render(g, contentX(), top() + RULE + 2, contentWidth(), textTop() - top() - RULE - 5, seconds);
        list(g, mouseX, mouseY);
    }

    private void list(GuiGraphics g, int mouseX, int mouseY) {
        int pointed = pointed(mouseX, mouseY);
        for (int i = first; i < Math.min(rows.size(), first + visible()); i++) {
            Row r = rows.get(i);
            int y = listTop() + (i - first) * ROW;
            int x = left() + PAD;
            if (r.page() == null) {
                text(g, Component.translatable("catalog.mechanica.stage." + r.stage()), x, y + 5, LIST - 10, BRASS);
                continue;
            }
            if (r.page() == page || i == pointed) {
                g.fill(x, y, contentX() - 6, y + ROW - 1, r.page() == page ? SELECTED : GRID);
            }
            g.renderItem(new ItemStack(r.page().item()), x, y);
            text(g, r.page().item().getDescription(), x + 18, y + 5, LIST - 28, TEXT);
        }
        int hidden = rows.size() - visible();
        if (hidden > 0) {
            int track = visible() * ROW;
            int size = Math.max(8, track * visible() / rows.size());
            int y = listTop() + (track - size) * first / hidden;
            g.fill(contentX() - 7, y, contentX() - 5, y + size, BRASS);
        }
    }
}

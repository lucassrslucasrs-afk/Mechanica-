package com.mechanica.client.automation;

import com.mechanica.storage.minecraft.ProductionNetwork;
import com.mechanica.storage.minecraft.ProductionView;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

/** Tela da mesa de producao: recursos, maquinas e avisos, em abas. A roda do mouse rola a lista; apontar para um recurso mostra os totais. */
public final class ProductionScreen extends InstrumentScreen {
    private enum Tab { NOTICES, RESOURCES, MACHINES }

    private static final int WIDTH = 300;
    private static final int HEIGHT = 200;
    private static final int RULE = 32;
    private static final int TAB_TOP = 20;
    private static final int TAB_WIDTH = 72;
    private static final int LIST_TOP = 38;
    private static final int BAR_WIDTH = 34;
    private static final int NAME_WIDTH = 138;
    /** Borda direita de cada coluna de numeros, a partir da esquerda do visor. */
    private static final int[] RESOURCE_COLUMNS = {172, 206, 240, 284};
    private static final int[] MACHINE_COLUMNS = {172, 246, 284};
    private static final int ROWS = (HEIGHT - LIST_TOP - PAD) / LINE - 2;
    private static final double LONG_MINUTES = 600.0;

    private ProductionView view;
    private Tab tab = Tab.NOTICES;
    private int scroll;

    private ProductionScreen(BlockPos pos, ProductionView view) {
        super(Component.translatable("block.mechanica.production_desk"), pos, WIDTH, HEIGHT);
        this.view = view;
    }

    /** Resposta do servidor. */
    public static void receive(ProductionNetwork.View packet) {
        Minecraft mc = Minecraft.getInstance();
        if (packet.open()) {
            mc.setScreen(new ProductionScreen(packet.pos(), packet.content()));
        } else if (mc.screen instanceof ProductionScreen open && open.pos.equals(packet.pos())) {
            open.view = packet.content();
            open.answered();
        }
    }

    @Override
    protected void refresh() {
        PacketDistributor.sendToServer(new ProductionNetwork.Request(pos));
    }

    private int rowCount() {
        return switch (tab) {
            case NOTICES -> view.notices().size();
            case RESOURCES -> view.resources().size();
            case MACHINES -> view.groups().size();
        };
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        int index = (int) Math.floor((x - left() - PAD) / TAB_WIDTH);
        if (y >= top() + TAB_TOP && y < top() + RULE && index >= 0 && index < Tab.values().length) {
            tab = Tab.values()[index];
            scroll = 0;
            return true;
        }
        return super.mouseClicked(x, y, button);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        scroll -= (int) Math.signum(vertical);
        return true;
    }

    // ---------- desenho ----------

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        scroll = Math.clamp(scroll, 0, Math.max(0, rowCount() - ROWS)); // a lista pode ter encolhido
        int x = left() + PAD;
        int y = top();
        frame(g, left(), y, RULE);
        text(g, title, x, y + 9, 140, TEXT);
        right(g, Component.translatable("production.mechanica.scope", view.machines(), view.radius()).getString(), left() + WIDTH - PAD, y + 9, DIM);
        for (Tab t : Tab.values()) {
            int tx = x + t.ordinal() * TAB_WIDTH;
            if (t == tab) {
                g.fill(tx, y + TAB_TOP, tx + TAB_WIDTH - 2, y + RULE, SELECTED);
            }
            text(g, Component.translatable("production.mechanica.tab." + t.name().toLowerCase(Locale.ROOT)), tx + 4, y + TAB_TOP + 2, TAB_WIDTH - 8,
                    t == tab ? BRASS : DIM);
        }
        header(g, x, y + LIST_TOP);
        for (int i = 0; i < Math.min(ROWS, rowCount() - scroll); i++) {
            row(g, scroll + i, x, y + LIST_TOP + (i + 1) * LINE);
        }
        int pointed = scroll + (mouseY - y - LIST_TOP) / LINE - 1;
        if (tab == Tab.RESOURCES && mouseX >= x && mouseX < x + WIDTH - 2 * PAD && mouseY >= y + LIST_TOP + LINE
                && pointed < Math.min(rowCount(), scroll + ROWS)) {
            ProductionView.Resource r = view.resources().get(pointed);
            text(g, Component.translatable("production.mechanica.totals", r.name(), r.consumed(), r.produced()), x, y + HEIGHT - PAD - LINE,
                    WIDTH - 2 * PAD, BRASS);
        }
    }

    private void header(GuiGraphics g, int x, int y) {
        switch (tab) {
            case NOTICES -> {
                if (view.notices().isEmpty()) {
                    text(g, Component.translatable("production.mechanica.all_good"), x, y + LINE, WIDTH - 2 * PAD, GOOD);
                }
            }
            case RESOURCES -> {
                text(g, Component.translatable("production.mechanica.per_minute"), x, y, NAME_WIDTH, DIM);
                columns(g, x, y, RESOURCE_COLUMNS, "stock", "uses", "makes", "lasts");
            }
            case MACHINES -> columns(g, x, y, MACHINE_COLUMNS, "working", "rate", "capacity");
        }
    }

    private void columns(GuiGraphics g, int x, int y, int[] edges, String... names) {
        for (int i = 0; i < edges.length; i++) {
            right(g, Component.translatable("production.mechanica.column." + names[i]).getString(), x + edges[i], y, DIM);
        }
    }

    private void row(GuiGraphics g, int i, int x, int y) {
        switch (tab) {
            case NOTICES -> {
                ProductionView.Notice n = view.notices().get(i);
                g.fill(x, y + 2, x + 3, y + 5, n.severe() ? BAD : BRASS);
                text(g, n.text(), x + 7, y, WIDTH - 2 * PAD - 7, n.severe() ? BAD : TEXT);
            }
            case RESOURCES -> {
                ProductionView.Resource r = view.resources().get(i);
                text(g, r.name(), x, y, NAME_WIDTH, TEXT);
                right(g, r.stock() == ProductionView.NO_STOCK ? "-" : shortNumber(r.stock()), x + RESOURCE_COLUMNS[0], y, TEXT);
                right(g, rate(r.consumedPerMinute()), x + RESOURCE_COLUMNS[1], y, DIM);
                right(g, rate(r.producedPerMinute()), x + RESOURCE_COLUMNS[2], y, r.producedPerMinute() > 0.0F ? GOOD : DIM);
                right(g, minutes(r.minutesLeft()), x + RESOURCE_COLUMNS[3], y, r.minutesLeft() < 5.0F ? BAD : DIM);
            }
            case MACHINES -> {
                ProductionView.Group m = view.groups().get(i);
                text(g, m.name(), x, y, NAME_WIDTH, TEXT);
                right(g, m.working() + "/" + m.machines(), x + MACHINE_COLUMNS[0], y, m.working() == 0 ? BAD : TEXT);
                int bar = x + MACHINE_COLUMNS[0] + 6;
                g.fill(bar, y + 2, bar + BAR_WIDTH, y + 6, GRID);
                g.fill(bar, y + 2, bar + Math.round(BAR_WIDTH * Math.clamp(m.busy(), 0.0F, 1.0F)), y + 6, GOOD);
                right(g, rate(m.jobsPerMinute()), x + MACHINE_COLUMNS[1], y, TEXT);
                right(g, Float.isNaN(m.capacityPerMinute()) ? "-" : rate(m.capacityPerMinute()), x + MACHINE_COLUMNS[2], y, DIM);
            }
        }
    }

    // ---------- numeros ----------

    private static String rate(float perMinute) {
        return perMinute == 0.0F ? "-" : String.format(Locale.ROOT, perMinute >= 100.0F ? "%.0f" : "%.1f", perMinute);
    }

    private static String shortNumber(long n) {
        return n < 100_000L ? String.valueOf(n) : String.format(Locale.ROOT, "%.0fk", n / 1000.0);
    }

    private static String minutes(float m) {
        return Float.isNaN(m) || m > LONG_MINUTES ? "-" : String.format(Locale.ROOT, m < 10.0F ? "%.1f min" : "%.0f min", m);
    }
}

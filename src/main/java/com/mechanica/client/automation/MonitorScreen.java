package com.mechanica.client.automation;

import com.mechanica.api.sensor.Quantity;
import com.mechanica.automation.minecraft.MonitorNetwork;
import com.mechanica.automation.minecraft.MonitorView;
import com.mechanica.automation.monitor.ChartScale;
import com.mechanica.automation.monitor.EventLog;
import com.mechanica.automation.sensor.QuantityFormat;
import com.mechanica.client.ClientConfig;
import com.mechanica.physics.units.TemperatureDisplayUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

/** Tela do painel. Clicar numa leitura mostra o historico dela. */
public final class MonitorScreen extends InstrumentScreen {
    private static final int WIDTH = 256;
    private static final int HEIGHT = 202;
    private static final int RULE = 31;
    private static final int LIST_WIDTH = 116;
    private static final int LIST_TOP = 40;
    private static final int CHART_LEFT = PAD + LIST_WIDTH + 6;
    private static final int CHART_HEIGHT = 62;
    private static final int LOWER_TOP = 130;
    private static final int MAX_ROWS = 8;
    private static final int TICKS_PER_SECOND = 20;
    private static final int SECONDS_PER_MINUTE = 60;

    private MonitorView view;
    private Quantity wanted;

    private MonitorScreen(BlockPos pos, MonitorView view) {
        super(view.name(), pos, WIDTH, HEIGHT);
        this.view = view;
    }

    /** Resposta do servidor. */
    public static void receive(MonitorNetwork.View packet) {
        Minecraft mc = Minecraft.getInstance();
        if (packet.open()) {
            mc.setScreen(new MonitorScreen(packet.pos(), packet.content()));
        } else if (mc.screen instanceof MonitorScreen open && open.pos.equals(packet.pos())) {
            open.view = packet.content();
            open.answered();
        }
    }

    @Override
    protected void refresh() {
        PacketDistributor.sendToServer(new MonitorNetwork.Request(pos, wanted));
    }

    private List<Quantity> rows() {
        return view.readings().keySet().stream().filter(q -> q != Quantity.MACHINE_STATE).limit(MAX_ROWS).toList();
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        int row = (int) Math.floor((y - top() - LIST_TOP) / LINE);
        if (x >= left() + PAD && x < left() + PAD + LIST_WIDTH && row >= 0 && row < rows().size()) {
            wanted = rows().get(row);
            refresh();
            return true;
        }
        return super.mouseClicked(x, y, button);
    }

    // ---------- desenho ----------

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        int x = left();
        int y = top();
        frame(g, x, y, RULE);
        g.fill(x + PAD, y + 9, x + PAD + 6, y + 15, view.trouble() ? BAD : GOOD);
        text(g, title, x + PAD + 10, y + 8, WIDTH - 2 * PAD - 10, TEXT);
        text(g, view.status(), x + PAD + 10, y + 19, WIDTH - 2 * PAD - 10, view.trouble() ? BAD : TEXT);
        list(g, x + PAD, y + LIST_TOP);
        chart(g, x + CHART_LEFT, y + LIST_TOP, WIDTH - PAD - CHART_LEFT);
        summary(g, x + PAD, y + LOWER_TOP);
        problems(g, x + CHART_LEFT, y + LOWER_TOP, WIDTH - PAD - CHART_LEFT);
    }

    private void list(GuiGraphics g, int x, int y) {
        for (Quantity q : rows()) {
            if (q == view.charted()) {
                g.fill(x, y - 1, x + LIST_WIDTH, y + LINE - 2, SELECTED);
            }
            pair(g, label(q), reading(q, view.readings().get(q)), x, y);
            y += LINE;
        }
    }

    private static String reading(Quantity q, double value) {
        if (q != Quantity.TEMPERATURE) {
            return QuantityFormat.of(q, value);
        }
        TemperatureDisplayUnit unit = ClientConfig.TEMPERATURE_UNIT.get();
        return String.format(Locale.ROOT, "%.0f %s", unit.fromKelvin(value), unit.symbol());
    }

    /** O servidor manda temperaturas em Celsius; aqui passam para a unidade escolhida. */
    private float[] history() {
        float[] series = view.history().clone();
        for (int i = 0; view.charted() == Quantity.TEMPERATURE && i < series.length; i++) {
            series[i] = (float) ClientConfig.TEMPERATURE_UNIT.get().fromKelvin(QuantityFormat.fromFriendly(Quantity.TEMPERATURE, series[i]));
        }
        return series;
    }

    private void chart(GuiGraphics g, int x, int y, int w) {
        g.fill(x, y, x + w, y + CHART_HEIGHT, GRID);
        g.fill(x + 1, y + 1, x + w - 1, y + CHART_HEIGHT - 1, GLASS);
        g.fill(x + 1, y + CHART_HEIGHT / 2, x + w - 1, y + CHART_HEIGHT / 2 + 1, GRID);
        if (view.charted() == null) {
            return;
        }
        float[] series = history();
        ChartScale scale = ChartScale.of(series);
        int inner = w - 2;
        int span = CHART_HEIGHT - 3;
        int previous = -1;
        for (int column = 0; column < inner && series.length > 0; column++) {
            float value = series[column * series.length / inner];
            if (Float.isNaN(value)) {
                previous = -1;
                continue;
            }
            int now = y + 1 + (int) Math.round(span * (1.0 - scale.fraction(value)));
            int from = previous < 0 ? now : previous;
            g.fill(x + 1 + column, Math.min(from, now), x + 2 + column, Math.max(from, now) + 1, GOOD);
            previous = now;
        }
        right(g, compact(scale.max()), x + w - 3, y + 3, DIM);
        right(g, compact(scale.min()), x + w - 3, y + CHART_HEIGHT - 10, DIM);
        text(g, Component.translatable("monitor.mechanica.history", label(view.charted()), series.length), x, y + CHART_HEIGHT + 3, w, DIM);
    }

    private void summary(GuiGraphics g, int x, int y) {
        g.fill(x, y - 4, x + LIST_WIDTH, y - 3, GRID);
        if (!Float.isNaN(view.load())) {
            pair(g, Component.translatable("monitor.mechanica.load"), percent(view.load()), x, y);
            int bar = (int) (Math.clamp(view.load(), 0.0F, 1.0F) * (LIST_WIDTH - 4));
            g.fill(x + 2, y + LINE - 1, x + LIST_WIDTH - 2, y + LINE + 2, GRID);
            g.fill(x + 2, y + LINE - 1, x + 2 + bar, y + LINE + 2, view.load() > 1.0F ? BAD : GOOD);
            y += LINE + 5;
        }
        if (view.totals() != null) {
            pair(g, Component.translatable("monitor.mechanica.energy"), QuantityFormat.of(Quantity.ENERGY, view.totals().receivedJoules()), x, y);
            if (!Double.isNaN(view.totals().efficiency())) {
                y += LINE;
                pair(g, Component.translatable("monitor.mechanica.efficiency"), percent(view.totals().efficiency()), x, y);
            }
            if (view.totals().jobs() > 0) {
                y += LINE;
                pair(g, Component.translatable("monitor.mechanica.production"), String.valueOf(view.totals().jobs()), x, y);
                if (!Float.isNaN(view.jobsPerMinute())) {
                    y += LINE;
                    pair(g, Component.translatable("monitor.mechanica.rate"), String.format(Locale.ROOT, "%.1f", view.jobsPerMinute()), x, y);
                }
            }
        }
    }

    /** Alarmes ativos primeiro, depois os problemas passados. */
    private void problems(GuiGraphics g, int x, int y, int w) {
        g.fill(x, y - 4, x + w, y - 3, GRID);
        List<Component> lines = new ArrayList<>();
        for (String alarm : view.alarms()) {
            lines.add(Component.translatable("monitor.mechanica.alarm", alarm));
        }
        int active = lines.size();
        for (EventLog.Event e : view.events()) {
            Component state = Component.translatable("machine.mechanica.state." + e.state().name().toLowerCase(Locale.ROOT));
            lines.add(e.count() > 1 ? Component.translatable("monitor.mechanica.event.repeated", ago(e.tick()), state, e.count())
                    : Component.translatable("monitor.mechanica.event", ago(e.tick()), state));
        }
        if (lines.isEmpty()) {
            lines.add(Component.translatable("monitor.mechanica.no_events"));
        }
        for (int i = 0; i < Math.min(lines.size(), (HEIGHT - PAD - LOWER_TOP) / LINE); i++) {
            text(g, lines.get(i), x, y + i * LINE, w, i < active ? BAD : DIM);
        }
    }

    // ---------- textos ----------

    private static Component label(Quantity q) {
        return Component.translatable("sensor.mechanica.quantity." + q.name().toLowerCase(Locale.ROOT));
    }

    private static String percent(double fraction) {
        return String.format(Locale.ROOT, "%.0f%%", 100.0 * fraction);
    }

    private static String compact(double value) {
        return String.format(Locale.ROOT, Math.abs(value) >= 100.0 || value == Math.rint(value) ? "%.0f" : "%.2f", value);
    }

    private static Component ago(long ticks) {
        long seconds = ticks / TICKS_PER_SECOND;
        return seconds < SECONDS_PER_MINUTE ? Component.translatable("monitor.mechanica.seconds", seconds)
                : Component.translatable("monitor.mechanica.minutes", seconds / SECONDS_PER_MINUTE);
    }

    /** Nome a esquerda, no espaco que o valor deixar. */
    private void pair(GuiGraphics g, Component name, String value, int x, int y) {
        text(g, name, x + 2, y, LIST_WIDTH - 8 - font.width(value), DIM);
        right(g, value, x + LIST_WIDTH - 2, y, TEXT);
    }


}

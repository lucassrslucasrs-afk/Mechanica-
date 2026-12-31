package com.mechanica.client.industrial;

import com.mechanica.client.ClientConfig;
import com.mechanica.client.automation.InstrumentScreen;
import com.mechanica.industrial.minecraft.IndustrialController.Command;
import com.mechanica.industrial.minecraft.IndustrialPanelNetwork;
import com.mechanica.industrial.minecraft.PanelView;
import com.mechanica.api.machine.MachineState;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Tela do painel industrial: leituras do motor de verdade a esquerda, pecas, faltas, alertas e manutencao a direita, e os
 * controles embaixo. Tudo o que muda passa pelo servidor.
 */
public final class IndustrialPanelScreen extends InstrumentScreen {
    private static final int WIDTH = 340;
    private static final int HEIGHT = 226;
    private static final int RULE = 31;
    private static final int COLUMN = 150;
    private static final int TOP = 38;
    private static final int BUTTONS = 166;
    private static final int BUTTON_H = 16;
    private static final double STEP = 0.1;

    private PanelView view;

    private IndustrialPanelScreen(BlockPos pos, PanelView view) {
        super(view.title(), pos, WIDTH, HEIGHT);
        this.view = view;
    }

    public static void receive(IndustrialPanelNetwork.View packet) {
        Minecraft mc = Minecraft.getInstance();
        if (packet.open()) {
            mc.setScreen(new IndustrialPanelScreen(packet.pos(), packet.content()));
        } else if (mc.screen instanceof IndustrialPanelScreen open && open.pos.equals(packet.pos())) {
            open.view = packet.content();
            open.answered();
            open.rebuildWidgets();
        }
    }

    @Override
    protected void refresh() {
        PacketDistributor.sendToServer(new IndustrialPanelNetwork.Request(pos));
    }

    private void send(Command command, double value) {
        PacketDistributor.sendToServer(new IndustrialPanelNetwork.Order(pos, command, value));
    }

    @Override
    protected void init() {
        int x = left() + PAD;
        int y = top() + BUTTONS;
        int w = (WIDTH - 2 * PAD - 8) / 5;
        add(x, y, w, Component.translatable("panel.mechanica.on"), () -> send(Command.ON, 1));
        add(x + (w + 2), y, w, Component.translatable("panel.mechanica.off"), () -> send(Command.OFF, 0));
        add(x + 2 * (w + 2), y, w, Component.translatable("panel.mechanica.start"), () -> send(Command.START, 1));
        add(x + 3 * (w + 2), y, w, Component.translatable(view.protect() ? "panel.mechanica.protect_on" : "panel.mechanica.protect_off"),
                () -> send(Command.PROTECT, view.protect() ? 0 : 1));
        add(x + 4 * (w + 2), y, w, Component.translatable("panel.mechanica.service"), () -> send(Command.SERVICE, 1));
        int y2 = y + BUTTON_H + 4;
        int third = (WIDTH - 2 * PAD - 8) / 3;
        stepper(x, y2, third, view.has(PanelView.POWER), "panel.mechanica.power", view.power(), Command.POWER, STEP, 1.0);
        stepper(x + third + 4, y2, third, view.has(PanelView.SPEED), "panel.mechanica.speed", view.speed(), Command.SPEED, STEP, 1.0);
        stepper(x + 2 * (third + 4), y2, third, view.has(PanelView.PRIORITY), "panel.mechanica.priority", view.priority(), Command.PRIORITY, 1.0, 3.0);
    }

    private void add(int x, int y, int w, Component label, Runnable action) {
        addRenderableWidget(Button.builder(label, b -> action.run()).bounds(x, y, w, BUTTON_H).build());
    }

    /** Botoes de menos e mais ao lado do valor; apagados onde o motor nao tem esse controle. */
    private void stepper(int x, int y, int w, boolean active, String key, double value, Command command, double step, double max) {
        if (!active) {
            return; // este motor nao tem esse controle
        }
        Button minus = Button.builder(Component.literal("-"), b -> send(command, Math.max(0.0, value - step))).bounds(x, y + 10, 16, BUTTON_H).build();
        Button plus = Button.builder(Component.literal("+"), b -> send(command, Math.min(max, value + step))).bounds(x + w - 16, y + 10, 16, BUTTON_H).build();
        minus.active = active;
        plus.active = active;
        addRenderableWidget(minus);
        addRenderableWidget(plus);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(g, mouseX, mouseY, partialTick);
        frame(g, left(), top(), RULE);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        int x = left();
        int y = top();
        boolean trouble = view.state() == MachineState.DAMAGED || view.state() == MachineState.OVERHEATED || view.state() == MachineState.OVERLOADED
                || view.state() == MachineState.BLOCKED || !view.missing().isEmpty();
        g.fill(x + PAD, y + 9, x + PAD + 6, y + 15, trouble ? BAD : view.state() == MachineState.OPERATING ? GOOD : DIM);
        text(g, Component.empty().append(view.title()).append(" · ").append(Component.translatable("panel.mechanica.state." + view.state().name().toLowerCase(Locale.ROOT))),
                x + PAD + 10, y + 8, WIDTH - 2 * PAD - 10, TEXT);
        text(g, view.config(), x + PAD + 10, y + 19, WIDTH - 2 * PAD - 10, DIM);
        readings(g, x + PAD, y + TOP);
        int rx = x + PAD + COLUMN + 6;
        int rw = WIDTH - PAD - (rx - x);
        int ry = section(g, "panel.mechanica.installed", view.installed(), rx, y + TOP, rw, TEXT, 5);
        List<Component> trouble2 = new java.util.ArrayList<>(view.missing());
        trouble2.addAll(view.alerts());
        ry = section(g, "panel.mechanica.alerts", trouble2, rx, ry + 3, rw, BAD, 4);
        section(g, "panel.mechanica.maintenance", view.maintenance(), rx, ry + 3, rw, BRASS, 3);
        int y2 = y + BUTTONS + BUTTON_H + 4;
        int third = (WIDTH - 2 * PAD - 8) / 3;
        label(g, "panel.mechanica.power", view.has(PanelView.POWER), percent(view.power()), x + PAD, y2, third);
        label(g, "panel.mechanica.speed", view.has(PanelView.SPEED), percent(view.speed()), x + PAD + third + 4, y2, third);
        label(g, "panel.mechanica.priority", view.has(PanelView.PRIORITY), String.valueOf(view.priority()), x + PAD + 2 * (third + 4), y2, third);
    }

    private void label(GuiGraphics g, String key, boolean active, String value, int x, int y, int w) {
        text(g, Component.translatable(key), x, y, w, active ? DIM : GRID);
        if (active) {
            String s = value;
            g.drawString(font, s, x + (w - font.width(s)) / 2, y + 14, TEXT, false);
        }
    }

    private void readings(GuiGraphics g, int x, int y) {
        pair(g, "panel.mechanica.rpm", String.format(Locale.ROOT, "%.0f", view.rpm()), x, y);
        pair(g, "panel.mechanica.torque", String.format(Locale.ROOT, "%.0f N·m", view.torque()), x, y += LINE);
        pair(g, "panel.mechanica.watts", kw(view.watts()), x, y += LINE);
        pair(g, "panel.mechanica.available", kw(view.available()), x, y += LINE);
        pair(g, "panel.mechanica.consumption", kw(view.consumption()), x, y += LINE);
        pair(g, "panel.mechanica.temperature", temperature(), x, y += LINE);
        pair(g, "panel.mechanica.efficiency", percent(view.efficiency()), x, y += LINE);
        pair(g, "panel.mechanica.load", percent(view.load()), x, y += LINE);
        bar(g, x, y + LINE - 1, view.load(), view.load() > 1.0F ? BAD : GOOD);
        pair(g, "panel.mechanica.wear", percent(view.wear()), x, y += LINE + 4);
        bar(g, x, y + LINE - 1, view.wear(), view.wear() > 0.8F ? BAD : view.wear() > 0.5F ? BRASS : GOOD);
        pair(g, "panel.mechanica.running", Component.translatable(view.on() ? "panel.mechanica.yes" : "panel.mechanica.no").getString(), x, y += LINE + 4);
    }

    private void bar(GuiGraphics g, int x, int y, float fraction, int color) {
        g.fill(x + 2, y, x + COLUMN - 2, y + 2, GRID);
        g.fill(x + 2, y, x + 2 + (int) (Math.clamp(fraction, 0.0F, 1.0F) * (COLUMN - 4)), y + 2, color);
    }

    private void pair(GuiGraphics g, String key, String value, int x, int y) {
        text(g, Component.translatable(key), x, y, COLUMN - font.width(value) - 4, DIM);
        right(g, value, x + COLUMN, y, TEXT);
    }

    private int section(GuiGraphics g, String key, List<Component> lines, int x, int y, int w, int color, int max) {
        text(g, Component.translatable(key), x, y, w, BRASS);
        y += LINE;
        if (lines.isEmpty()) {
            text(g, Component.translatable("panel.mechanica.none"), x + 4, y, w - 4, DIM);
            return y + LINE;
        }
        for (int i = 0; i < Math.min(max, lines.size()); i++) {
            text(g, lines.get(i), x + 4, y, w - 4, color);
            y += LINE - 1;
        }
        return y + 1;
    }

    private String temperature() {
        if (Float.isNaN(view.kelvin())) {
            return "—";
        }
        var unit = ClientConfig.TEMPERATURE_UNIT.get();
        String now = String.format(Locale.ROOT, "%.0f", unit.fromKelvin(view.kelvin()));
        return Float.isNaN(view.maxKelvin()) ? now + " " + unit.symbol() : now + "/" + String.format(Locale.ROOT, "%.0f", unit.fromKelvin(view.maxKelvin())) + " " + unit.symbol();
    }

    private static String kw(float watts) {
        return Math.abs(watts) >= 1.0e6F ? String.format(Locale.ROOT, "%.2f MW", watts / 1.0e6F) : String.format(Locale.ROOT, "%.1f kW", watts / 1000.0F);
    }

    private static String percent(double f) {
        return String.format(Locale.ROOT, "%.0f%%", 100.0 * f);
    }
}

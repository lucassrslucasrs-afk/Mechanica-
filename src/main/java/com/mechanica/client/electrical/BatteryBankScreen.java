package com.mechanica.client.electrical;

import com.mechanica.client.automation.InstrumentScreen;
import com.mechanica.electrical.minecraft.BatteryBankBlockEntity;
import com.mechanica.electrical.minecraft.BatteryBankNetwork;
import com.mechanica.electrical.storage.BatteryPolicy;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

/** Tela da central de baterias: o banco todo como uma bateria so, e os comandos. */
public final class BatteryBankScreen extends InstrumentScreen {
    private static final int WIDTH = 300;
    private static final int HEIGHT = 196;
    private static final int RULE = 24;
    private static final int TOP = 32;
    private static final int BUTTONS = 140;
    private static final int BUTTON_H = 16;
    private static final double STEP = 0.1;

    private BatteryBankBlockEntity.Report report;

    private BatteryBankScreen(BlockPos pos, BatteryBankBlockEntity.Report report) {
        super(Component.translatable("block.mechanica.battery_bank"), pos, WIDTH, HEIGHT);
        this.report = report;
    }

    public static void receive(BatteryBankNetwork.View packet) {
        Minecraft mc = Minecraft.getInstance();
        if (packet.open()) {
            mc.setScreen(new BatteryBankScreen(packet.pos(), packet.report()));
        } else if (mc.screen instanceof BatteryBankScreen open && open.pos.equals(packet.pos())) {
            open.report = packet.report();
            open.answered();
            open.rebuildWidgets();
        }
    }

    @Override
    protected void refresh() {
        PacketDistributor.sendToServer(new BatteryBankNetwork.Request(pos));
    }

    private void send(BatteryPolicy.Mode mode, double reserve) {
        PacketDistributor.sendToServer(new BatteryBankNetwork.Order(pos, mode.ordinal(), reserve));
    }

    @Override
    protected void init() {
        int x = left() + PAD;
        int y = top() + BUTTONS;
        int w = (WIDTH - 2 * PAD - 6) / 4;
        BatteryPolicy p = report.policy();
        BatteryPolicy.Mode[] modes = BatteryPolicy.Mode.values();
        for (int i = 0; i < modes.length; i++) {
            BatteryPolicy.Mode m = modes[i];
            Button b = Button.builder(Component.translatable("renewable.mechanica.bank.mode." + m.name().toLowerCase(Locale.ROOT)), k -> send(m, p.reserve()))
                    .bounds(x + i * (w + 2), y, w, BUTTON_H).build();
            b.active = p.mode() != m;
            addRenderableWidget(b);
        }
        int y2 = y + BUTTON_H + 6;
        addRenderableWidget(Button.builder(Component.literal("-"), k -> send(p.mode(), Math.max(0.0, p.reserve() - STEP))).bounds(x + 120, y2, 16, BUTTON_H).build());
        addRenderableWidget(Button.builder(Component.literal("+"), k -> send(p.mode(), Math.min(BatteryPolicy.MAX_RESERVE, p.reserve() + STEP))).bounds(x + 184, y2, 16, BUTTON_H).build());
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(g, mouseX, mouseY, partialTick);
        frame(g, left(), top(), RULE);
    }

    private static String kw(double watts) {
        return String.format(Locale.ROOT, "%.1f kW", watts / 1000.0);
    }

    private static String mj(double joules) {
        return String.format(Locale.ROOT, "%.1f MJ", joules / 1.0e6);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        int x = left() + PAD;
        int y = top();
        BatteryBankBlockEntity.Report r = report;
        text(g, Component.translatable("block.mechanica.battery_bank").append(" · ").append(Component.translatable("renewable.mechanica.bank.count", r.batteries())),
                x, y + 8, WIDTH - 2 * PAD, TEXT);
        y += TOP;
        double c = r.charge();
        g.fill(x, y, x + WIDTH - 2 * PAD, y + 10, GRID);
        g.fill(x, y, x + (int) ((WIDTH - 2 * PAD) * Math.clamp(c, 0.0, 1.0)), y + 10, c < r.policy().reserve() + 0.05 ? BAD : GOOD);
        int reserveX = x + (int) ((WIDTH - 2 * PAD) * r.policy().reserve());
        g.fill(reserveX, y - 2, reserveX + 1, y + 12, BRASS);
        right(g, Math.round(100 * c) + "%", x + WIDTH - 2 * PAD - 2, y + 1, TEXT);
        y += 16;
        pair(g, "renewable.mechanica.bank.stored", mj(r.storedJoules()) + " / " + mj(r.capacityJoules()), x, y);
        String flow = r.watts() > 1.0 ? Component.translatable("renewable.mechanica.bank.giving", kw(r.watts())).getString()
                : r.watts() < -1.0 ? Component.translatable("renewable.mechanica.bank.taking", kw(-r.watts())).getString()
                : Component.translatable("renewable.mechanica.bank.idle").getString();
        pair(g, "renewable.mechanica.bank.flow", flow, x, y += LINE);
        pair(g, "renewable.mechanica.bank.time", time(r), x, y += LINE);
        pair(g, "renewable.mechanica.bank.limits", kw(r.maxChargeWatts()) + " / " + kw(r.maxDischargeWatts()), x, y += LINE);
        pair(g, "renewable.mechanica.bank.temperature", String.format(Locale.ROOT, "%.0f °C", r.hottestKelvin() - 273.15), x, y += LINE);
        if (r.stopped() > 0) {
            text(g, Component.translatable("renewable.mechanica.bank.stopped", r.stopped()), x, y += LINE, WIDTH - 2 * PAD, BAD);
        } else {
            y += LINE;
        }
        if (r.redstoneOff()) {
            text(g, Component.translatable("renewable.mechanica.bank.redstone"), x, y + LINE, WIDTH - 2 * PAD, BRASS);
        }
        int y2 = top() + BUTTONS + BUTTON_H + 6;
        text(g, Component.translatable("renewable.mechanica.bank.reserve"), x, y2 + 4, 110, DIM);
        String s = Math.round(100 * r.policy().reserve()) + "%";
        g.drawString(font, s, x + 160 - font.width(s) / 2, y2 + 4, TEXT, false);
    }

    private String time(BatteryBankBlockEntity.Report r) {
        if (r.watts() > 1.0) {
            double left = Math.max(0.0, r.storedJoules() - r.policy().reserve() * r.capacityJoules());
            return Component.translatable("renewable.mechanica.bank.empty_in", clock(left / r.watts())).getString();
        }
        if (r.watts() < -1.0) {
            return Component.translatable("renewable.mechanica.bank.full_in", clock((r.capacityJoules() - r.storedJoules()) / -r.watts())).getString();
        }
        return "—";
    }

    private static String clock(double seconds) {
        long s = Math.round(seconds);
        return s >= 3600 ? String.format(Locale.ROOT, "%dh%02d", s / 3600, s % 3600 / 60) : String.format(Locale.ROOT, "%d:%02d", s / 60, s % 60);
    }

    private void pair(GuiGraphics g, String key, String value, int x, int y) {
        text(g, Component.translatable(key), x, y, 120, DIM);
        g.drawString(font, value, x + 122, y, TEXT, false);
    }
}

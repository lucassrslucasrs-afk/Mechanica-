package com.mechanica.client.backpack;

import com.mechanica.backpack.BackpackLayout;
import com.mechanica.backpack.energy.BackpackSettings;
import com.mechanica.backpack.minecraft.BackpackBatteryItem;
import com.mechanica.backpack.minecraft.BackpackCodecs;
import com.mechanica.backpack.minecraft.BackpackControls;
import com.mechanica.backpack.minecraft.BackpackData;
import com.mechanica.backpack.minecraft.BackpackNetwork;
import com.mechanica.backpack.minecraft.BackpackPropulsionItem;
import com.mechanica.backpack.minecraft.BackpackUpgradeItem;
import com.mechanica.backpack.propulsion.MicroTurbine;
import com.mechanica.backpack.propulsion.PropulsionKind;
import com.mechanica.backpack.propulsion.PropulsionSystem;
import com.mechanica.backpack.propulsion.PropulsionWear;
import com.mechanica.backpack.propulsion.SteamBoiler;
import com.mechanica.backpack.propulsion.ThrustMode;
import com.mechanica.backpack.propulsion.ThrustMotion;
import com.mechanica.industrial.minecraft.FuelCanisterItem;
import com.mechanica.registry.ModDataComponents;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Central de Controle da Mochila: energia e baterias, propulsao (estado, pressao, combustivel, autonomia, condicao das pecas),
 * os cinco espacos de melhoria e os comandos. So mostra: cada botao e uma ordem que o servidor confere.
 */
public final class BackpackCentralScreen extends Screen {
    private static final int W = 300;
    private static final int H = 206;
    private static final int STEEL = 0xFF5B6570;
    private static final int LIGHT = 0xFF97A3AF;
    private static final int DARK = 0xFF2C3238;
    private static final int GLASS = 0xFF10191A;
    private static final int BRASS = 0xFFD0A24A;
    private static final int TEXT = 0xFFD6E4DC;
    private static final int DIM = 0xFF7F948C;
    private static final int GOOD = 0xFF6FE08A;
    private static final int BAD = 0xFFFF6A50;
    private static final String[] TABS = {"energy", "propulsion", "upgrades", "control"};
    private static int tab;
    private String seen = "";

    /** Abre numa aba (para a vitrine). */
    public static BackpackCentralScreen at(int which) {
        tab = Math.clamp(which, 0, TABS.length - 1);
        return new BackpackCentralScreen();
    }

    public BackpackCentralScreen() {
        super(Component.translatable("backpack.mechanica.central.title"));
    }

    private static Component t(String key, Object... args) {
        return Component.translatable("backpack.mechanica.central." + key, args);
    }

    private ItemStack chest() {
        return minecraft.player.getItemBySlot(EquipmentSlot.CHEST);
    }

    private BackpackData data() {
        return chest().get(ModDataComponents.BACKPACK.get());
    }

    private int left() {
        return (width - W) / 2;
    }

    private int top() {
        return (height - H) / 2;
    }

    private static void send(int action) {
        PacketDistributor.sendToServer(new BackpackNetwork.Command(action));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    protected void init() {
        BackpackData d = data();
        if (d == null) {
            return;
        }
        int x = left();
        int y = top();
        for (int i = 0; i < TABS.length; i++) {
            int k = i;
            Button b = Button.builder(t("tab." + TABS[i]), btn -> {
                tab = k;
                rebuildWidgets();
            }).bounds(x + 6 + i * 72, y + 18, 70, 14).build();
            b.active = tab != i;
            addRenderableWidget(b);
        }
        int bx = x + 196;
        int by = y + 40;
        BackpackSettings s = d.settings();
        ItemStack module = module(d);
        switch (tab) {
            case 1 -> {
                if (!module.isEmpty()) {
                    var md = BackpackPropulsionItem.data(module);
                    addRenderableWidget(Button.builder(t(md.enabled() ? "on" : "off"), b -> send(BackpackControls.THRUST_TOGGLE)).bounds(bx, by, 96, 14).build());
                    addRenderableWidget(Button.builder(t("mode", Component.translatable("backpack.mechanica.mode." + md.thrustMode().name().toLowerCase(Locale.ROOT))),
                            b -> send(BackpackControls.THRUST_MODE)).bounds(bx, by + 16, 96, 14).build());
                    addRenderableWidget(Button.builder(t("intensity", md.intensity()), b -> send(BackpackControls.THRUST_INTENSITY)).bounds(bx, by + 32, 96, 14).build());
                    if (((BackpackPropulsionItem) module.getItem()).kind() == PropulsionKind.HYBRID) {
                        addRenderableWidget(Button.builder(t(md.electricFirst() ? "primary.electric" : "primary.fuel"), b -> send(BackpackControls.THRUST_PRIMARY)).bounds(bx, by + 48, 96, 14).build());
                    }
                    addRenderableWidget(Button.builder(t("repair"), b -> send(BackpackControls.FIELD_REPAIR)).bounds(bx, by + 140, 96, 14).build());
                }
            }
            case 2 -> {
                addRenderableWidget(Button.builder(Component.translatable("backpack.mechanica.panel.lantern." + s.lantern()), b -> send(BackpackControls.LANTERN_MODE)).bounds(bx, by, 64, 14).build());
                addRenderableWidget(Button.builder(Component.literal("☀" + s.lanternLevel()), b -> send(BackpackControls.LANTERN_LEVEL)).bounds(bx + 66, by, 30, 14).build());
                addRenderableWidget(Button.builder(Component.translatable(s.magnet() ? "backpack.mechanica.panel.magnet.on" : "backpack.mechanica.panel.magnet.off"),
                        b -> send(BackpackControls.MAGNET)).bounds(bx, by + 16, 96, 14).build());
                addRenderableWidget(Button.builder(Component.literal("-5"), b -> send(BackpackControls.RADIUS_DOWN_5)).bounds(bx, by + 32, 22, 14).build());
                addRenderableWidget(Button.builder(Component.literal("-"), b -> send(BackpackControls.RADIUS_DOWN)).bounds(bx + 24, by + 32, 22, 14).build());
                addRenderableWidget(Button.builder(Component.literal("+"), b -> send(BackpackControls.RADIUS_UP)).bounds(bx + 50, by + 32, 22, 14).build());
                addRenderableWidget(Button.builder(Component.literal("+5"), b -> send(BackpackControls.RADIUS_UP_5)).bounds(bx + 74, by + 32, 22, 14).build());
            }
            case 3 -> {
                addRenderableWidget(Button.builder(Component.translatable(s.magnetFirst() ? "backpack.mechanica.panel.first.magnet" : "backpack.mechanica.panel.first.lantern"),
                        b -> send(BackpackControls.PRIORITY)).bounds(bx, by, 96, 14).build());
                if (!module.isEmpty()) {
                    var md = BackpackPropulsionItem.data(module);
                    addRenderableWidget(Button.builder(t("mode", Component.translatable("backpack.mechanica.mode." + md.thrustMode().name().toLowerCase(Locale.ROOT))),
                            b -> send(BackpackControls.THRUST_MODE)).bounds(bx, by + 16, 96, 14).build());
                    addRenderableWidget(Button.builder(t("intensity", md.intensity()), b -> send(BackpackControls.THRUST_INTENSITY)).bounds(bx, by + 32, 96, 14).build());
                }
            }
            default -> {
            }
        }
        seen = signature();
    }

    private String signature() {
        BackpackData d = data();
        if (d == null) {
            return "";
        }
        ItemStack m = module(d);
        return d.settings() + "|" + (m.isEmpty() ? "" : BackpackPropulsionItem.data(m).enabled() + "" + BackpackPropulsionItem.data(m).mode()
                + BackpackPropulsionItem.data(m).intensity() + BackpackPropulsionItem.data(m).electricFirst()) + "|" + tab;
    }

    @Override
    public void tick() {
        if (data() == null) {
            onClose();
            return;
        }
        if (!signature().equals(seen)) {
            rebuildWidgets();
        }
    }

    static ItemStack module(BackpackData d) {
        NonNullList<ItemStack> items = d.items();
        for (int i = BackpackLayout.FIRST_UPGRADE; i < BackpackLayout.SIZE; i++) {
            if (BackpackLayout.unlocked(i, d.gen()) && items.get(i).getItem() instanceof BackpackPropulsionItem) {
                return items.get(i);
            }
        }
        return ItemStack.EMPTY;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        super.render(g, mx, my, partial);
        BackpackData d = data();
        if (d == null) {
            return;
        }
        int x = left();
        int y = top();
        g.drawString(font, title.copy().append(" " + d.gen().label()), x + 8, y + 6, TEXT, false);
        NonNullList<ItemStack> items = d.items();
        int main = 0;
        int sides = 0;
        for (int i = 0; i < BackpackLayout.SIZE; i++) {
            if (!items.get(i).isEmpty()) {
                if (i < BackpackLayout.MAIN) {
                    main++;
                } else if (i < BackpackLayout.FIRST_UPGRADE) {
                    sides++;
                }
            }
        }
        Component store = t("storage", main, BackpackLayout.MAIN, sides, BackpackLayout.SIDES, String.format(Locale.ROOT, "%.1f", d.massKg()));
        g.drawString(font, store, x + W - 8 - font.width(store), y + 6, BRASS, false);
        int tx = x + 10;
        int ty = y + 42;
        switch (tab) {
            case 0 -> energy(g, d, items, tx, ty);
            case 1 -> propulsion(g, d, tx, ty);
            case 2 -> upgrades(g, d, items, tx, ty);
            default -> control(g, tx, ty);
        }
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float partial) {
        super.renderBackground(g, mx, my, partial);
        int x = left();
        int y = top();
        g.fill(x, y, x + W, y + H, STEEL);
        g.fill(x, y, x + W, y + 2, LIGHT);
        g.fill(x, y, x + 2, y + H, LIGHT);
        g.fill(x, y + H - 2, x + W, y + H, DARK);
        g.fill(x + W - 2, y, x + W, y + H, DARK);
        g.fill(x + 6, y + 36, x + 190, y + H - 6, GLASS);
        g.fill(x + 192, y + 36, x + W - 6, y + H - 6, DARK);
    }

    private void line(GuiGraphics g, Component c, int x, int y, int color) {
        g.drawString(font, font.plainSubstrByWidth(c.getString(), 178), x, y, color, false);
    }

    private void bar(GuiGraphics g, int x, int y, double frac, int color) {
        g.fill(x, y, x + 170, y + 4, 0xFF1E3130);
        g.fill(x, y, x + (int) (170 * Math.clamp(frac, 0.0, 1.0)), y + 4, color);
    }

    private void energy(GuiGraphics g, BackpackData d, NonNullList<ItemStack> items, int x, int y) {
        if (d.generation() < 2) {
            line(g, Component.translatable("backpack.mechanica.panel.no_electric"), x, y, DIM);
            return;
        }
        BackpackCodecs.Status st = chest().getOrDefault(ModDataComponents.BACKPACK_STATUS.get(), BackpackCodecs.Status.OFF);
        double frac = st.capacity() <= 0.0F ? 0.0 : st.charge() / st.capacity();
        line(g, t("charge", Math.round(frac * 100), kj(st.charge()), kj(st.capacity())), x, y, TEXT);
        bar(g, x, y + 10, frac, frac > 0.2 ? GOOD : BAD);
        line(g, st.overload() ? Component.translatable("backpack.mechanica.panel.overload") : t("draw", String.format(Locale.ROOT, "%.0f", st.watts())), x, y + 18, st.overload() ? BAD : BRASS);
        line(g, t("batteries"), x, y + 34, TEXT);
        int row = 0;
        for (int i = BackpackLayout.Compartment.ENERGY.slot(); i < BackpackLayout.SIZE; i++) {
            ItemStack s = items.get(i);
            if (s.getItem() instanceof BackpackBatteryItem b && (i == BackpackLayout.Compartment.ENERGY.slot() || BackpackLayout.kind(i) == BackpackLayout.Kind.UPGRADE)) {
                var c = BackpackBatteryItem.state(s);
                String role = i == BackpackLayout.Compartment.ENERGY.slot() ? "main" : b.cell().auxiliary() ? "aux" : "extra";
                line(g, t("battery", t("role." + role), s.getHoverName(), Math.round(100.0 * c.charge() / b.cell().capacity()), c.serial() == 0L ? "—" : c.label()), x, y + 46 + row * 11, DIM);
                row++;
            }
        }
        if (row == 0) {
            line(g, Component.translatable("backpack.mechanica.panel.no_battery"), x, y + 46, BAD);
        }
    }

    private void propulsion(GuiGraphics g, BackpackData d, int x, int y) {
        ItemStack module = module(d);
        if (module.isEmpty()) {
            line(g, t("no_module"), x, y, DIM);
            return;
        }
        BackpackNetwork.View v = BackpackNetwork.seen;
        PropulsionKind kind = ((BackpackPropulsionItem) module.getItem()).kind();
        var md = BackpackPropulsionItem.data(module);
        PropulsionSystem.Status st = PropulsionSystem.Status.values()[Math.clamp(v.status(), 0, PropulsionSystem.Status.values().length - 1)];
        line(g, Component.translatable("backpack.mechanica.thrust.kind." + kind.name().toLowerCase(Locale.ROOT)).copy().append(" · ")
                .append(Component.translatable(md.enabled() ? "backpack.mechanica.thrust.status." + st.name().toLowerCase(Locale.ROOT) : "backpack.mechanica.thrust.off")), x, y, BRASS);
        double twr = ThrustMotion.twr(v.available(), v.massKg());
        line(g, t("thrust", Math.round(v.thrust()), Math.round(v.available()), String.format(Locale.ROOT, "%.2f", twr), String.format(Locale.ROOT, "%.0f", v.massKg())), x, y + 12, TEXT);
        bar(g, x, y + 22, v.available() <= 0 ? 0 : v.thrust() / v.available(), GOOD);
        int row = y + 30;
        if (kind == PropulsionKind.STEAM) {
            line(g, t("steam", String.format(Locale.ROOT, "%.1f", v.bar()), Math.round(v.boilerC()), String.format(Locale.ROOT, "%.1f", v.water())), x, row, TEXT);
            bar(g, x, row + 10, v.bar() / SteamBoiler.VALVE_BAR, v.bar() >= SteamBoiler.MIN_BAR ? GOOD : BAD);
            row += 16;
        } else if (kind != PropulsionKind.ELECTRIC) {
            line(g, t("fuel", String.format(Locale.ROOT, "%.2f", v.tankKg()), Math.round(v.engineC())), x, row, TEXT);
            bar(g, x, row + 10, (v.engineC() + 273.15) / MicroTurbine.LIMIT_K, v.engineC() + 273.15 < MicroTurbine.LIMIT_K ? GOOD : BAD);
            row += 16;
        }
        line(g, t("autonomy", time(autonomy(kind, v, d))), x, row, DIM);
        String[] parts = PropulsionWear.parts(kind);
        double[] wear = {v.kind() >= 0 ? v.wearA() : md.wearA(), v.kind() >= 0 ? v.wearB() : md.wearB()};
        for (int i = 0; i < 2; i++) {
            line(g, t("part", Component.translatable("backpack.mechanica.part." + parts[i]), Math.round(wear[i] * 100)), x, row + 14 + i * 16, TEXT);
            bar(g, x, row + 24 + i * 16, wear[i], wear[i] > 0.5 ? GOOD : wear[i] > PropulsionWear.SERVICE ? 0xFFF2C230 : BAD);
        }
        if (Math.min(wear[0], wear[1]) < PropulsionWear.SERVICE) {
            line(g, t("service_needed"), x, row + 48, BAD);
        }
    }

    /** Segundos pairando com o que ha agora (estimativa). */
    private static double autonomy(PropulsionKind kind, BackpackNetwork.View v, BackpackData d) {
        double hover = Math.min(v.massKg() * ThrustMotion.G, Math.max(1.0, v.available()));
        switch (kind) {
            case STEAM -> {
                return v.water() * SteamBoiler.LATENT / (hover * SteamBoiler.HEAT_PER_NEWTON);
            }
            case ELECTRIC -> {
                BackpackCodecs.Status st = Minecraft().player.getItemBySlot(EquipmentSlot.CHEST).getOrDefault(ModDataComponents.BACKPACK_STATUS.get(), BackpackCodecs.Status.OFF);
                return (st.charge() + st.auxCharge()) / (hover * 3.0);
            }
            default -> {
                ItemStack f = d.items().get(BackpackLayout.Compartment.FUEL.slot());
                double kg = v.tankKg() + (f.getItem() instanceof FuelCanisterItem ? f.getCount() * MicroTurbine.TANK_KG : 0.0);
                return kg / MicroTurbine.fuel(hover, MicroTurbine.REFERENCE_LHV, 1.0);
            }
        }
    }

    private static net.minecraft.client.Minecraft Minecraft() {
        return net.minecraft.client.Minecraft.getInstance();
    }

    private static String time(double s) {
        if (!Double.isFinite(s) || s <= 0.0) {
            return "0 s";
        }
        long t = Math.round(s);
        return t >= 60 ? (t / 60) + " min " + (t % 60) + " s" : t + " s";
    }

    private void upgrades(GuiGraphics g, BackpackData d, NonNullList<ItemStack> items, int x, int y) {
        BackpackCodecs.Status st = chest().getOrDefault(ModDataComponents.BACKPACK_STATUS.get(), BackpackCodecs.Status.OFF);
        for (int k = 0; k < BackpackLayout.UPGRADES; k++) {
            int i = BackpackLayout.FIRST_UPGRADE + k;
            ItemStack s = items.get(i);
            Component what;
            int color = TEXT;
            if (!BackpackLayout.unlocked(i, d.gen())) {
                what = t("locked");
                color = DIM;
            } else if (s.isEmpty()) {
                what = t("empty");
                color = DIM;
            } else if (s.getItem() instanceof BackpackUpgradeItem u) {
                boolean on = (st.onMask() & (u.kind() == BackpackUpgradeItem.Kind.LANTERN ? 2 : 4)) != 0;
                what = s.getHoverName().copy().append(" · ").append(t(on ? "active" : "idle"));
                color = on ? GOOD : TEXT;
            } else if (s.getItem() instanceof BackpackBatteryItem b) {
                what = s.getHoverName().copy().append(" · " + Math.round(100.0 * BackpackBatteryItem.state(s).charge() / b.cell().capacity()) + "%");
            } else {
                what = s.getHoverName();
            }
            line(g, Component.literal((k + 1) + ". ").append(what), x, y + k * 14, color);
        }
        BackpackSettings s = d.settings();
        line(g, t("magnet_radius", s.magnetRadius()), x, y + 80, DIM);
    }

    private void control(GuiGraphics g, int x, int y) {
        line(g, t("keys"), x, y, BRASS);
        line(g, t("key.jump", minecraft.options.keyJump.getTranslatedKeyMessage()), x, y + 14, TEXT);
        line(g, t("key.toggle", BackpackThrustClient.TOGGLE.getTranslatedKeyMessage()), x, y + 26, TEXT);
        line(g, t("key.mode", BackpackThrustClient.MODE.getTranslatedKeyMessage()), x, y + 38, TEXT);
        line(g, t("key.central", BackpackThrustClient.CENTRAL.getTranslatedKeyMessage()), x, y + 50, TEXT);
        line(g, t("key.hint"), x, y + 66, DIM);
        for (int i = 0; i < ThrustMode.values().length; i++) {
            ThrustMode m = ThrustMode.values()[i];
            line(g, Component.translatable("backpack.mechanica.mode." + m.name().toLowerCase(Locale.ROOT)).copy().append(": ")
                    .append(Component.translatable("backpack.mechanica.mode." + m.name().toLowerCase(Locale.ROOT) + ".tip")), x, y + 82 + i * 11, DIM);
        }
    }

    private static String kj(float j) {
        return j >= 1.0e6F ? String.format(Locale.ROOT, "%.2f MJ", j / 1.0e6F) : Math.round(j / 1000.0F) + " kJ";
    }
}

package com.mechanica.client.exoarmor;

import com.mechanica.client.gui.PanelScreen;
import com.mechanica.electrical.storage.Battery;
import com.mechanica.exoarmor.core.ExoCondition;
import com.mechanica.exoarmor.core.ExoPiece;
import com.mechanica.exoarmor.energy.ExoLoad;
import com.mechanica.exoarmor.energy.ExoPower;
import com.mechanica.exoarmor.energy.ExoProfile;
import com.mechanica.exoarmor.equipment.ExoCell;
import com.mechanica.exoarmor.equipment.ExoEvents;
import com.mechanica.exoarmor.equipment.ExoMechState;
import com.mechanica.exoarmor.equipment.ExoNetwork;
import com.mechanica.exoarmor.equipment.ExoPartItem;
import com.mechanica.exoarmor.equipment.ExoPowerState;
import com.mechanica.exoarmor.equipment.ExoSettings;
import com.mechanica.exoarmor.equipment.ExoStacks;
import com.mechanica.exoarmor.mechanics.ExoActuators;
import com.mechanica.exoarmor.mechanics.ExoJoint;
import com.mechanica.exoarmor.mechanics.ExoThrusters;
import com.mechanica.exoarmor.modules.ExoLoadout;
import com.mechanica.exoarmor.modules.ExoModule;
import com.mechanica.exoarmor.modules.ExoParts;
import com.mechanica.exoarmor.modules.ExoUpgrade;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Painel da exoarmadura, aberto pelo capacete: status, energia, mecanica, modulos, diagnostico e configuracoes. So le o que o
 * servidor ja mandou nos itens vestidos; botoes so pedem, o servidor confere e muda.
 */
public final class ExoScreen extends PanelScreen {
    private static final int W = 360;
    private static final int H = 206;
    private static final int TOP = 28;
    private static final int WARN = 0xFFF2C230;
    /** Largura de uma coluna de texto. */
    private static final int COL = 172;

    enum Tab { STATUS, ENERGY, MECHANICS, MODULES, DIAGNOSTICS, SETTINGS }

    private static Tab tab = Tab.STATUS;
    private static ExoPiece piece = ExoPiece.CHESTPLATE;
    private String seen = "";
    private int ticks;

    public ExoScreen() {
        super(Component.translatable("exoarmor.mechanica.ui.title"), W, H);
    }

    /** Abre numa aba (0 a 5). */
    public static ExoScreen at(int which) {
        tab = Tab.values()[Math.floorMod(which, Tab.values().length)];
        return new ExoScreen();
    }

    private Player player() {
        return minecraft.player;
    }

    private static Component t(String key, Object... args) {
        return Component.translatable("exoarmor.mechanica.ui." + key, args);
    }

    private static void send(ExoNetwork.Action a, int arg) {
        PacketDistributor.sendToServer(new ExoNetwork.Command(a, arg));
    }

    @Override
    protected void init() {
        int x = left() + 7;
        int w = (W - 14) / Tab.values().length;
        for (Tab each : Tab.values()) {
            Button b = Button.builder(t("tab." + each.name().toLowerCase(Locale.ROOT)), btn -> {
                tab = each;
                rebuildWidgets();
            }).bounds(x + each.ordinal() * w, top() + 7, w - 2, 16).build();
            b.active = each != tab;
            addRenderableWidget(b);
        }
        if (tab == Tab.MODULES) {
            moduleButtons();
        } else if (tab == Tab.SETTINGS) {
            settingsButtons();
        }
        seen = signature();
    }

    /** O que muda os botoes: modulos instalados, itens de modulo no inventario e ajustes. */
    private String signature() {
        Player p = player();
        StringBuilder s = new StringBuilder();
        for (ItemStack i : List.of(p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD), p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST),
                p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.LEGS), p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.FEET))) {
            s.append(ExoStacks.parts(i)).append(ExoStacks.armsParts(i)).append(ExoStacks.arms(i) != null).append('|');
        }
        for (int i = 0; i < 36; i++) {
            if (p.getInventory().getItem(i).getItem() instanceof ExoPartItem) {
                s.append(i).append(p.getInventory().getItem(i).getCount());
            }
        }
        ItemStack chest = ExoStacks.wornChest(p);
        return s.append(chest.isEmpty() ? "" : ExoStacks.settings(chest)).toString();
    }

    @Override
    public void tick() {
        if (++ticks % 5 == 0 && !signature().equals(seen)) {
            rebuildWidgets();
        }
    }

    // ------------------------------------------------------------------ modulos

    private ExoParts partsOf(ExoPiece p) {
        ExoLoadout l = ExoStacks.loadout(player());
        return l.parts().get(p);
    }

    /** Altura do texto de uma linha do painel. */
    private int rowY(int row) {
        return top() + TOP + 4 + row * 11;
    }

    private void moduleButtons() {
        int x = left() + 10;
        int y = top() + TOP + 2;
        for (ExoPiece p : ExoPiece.values()) {
            Button b = Button.builder(Component.translatable("exoarmor.mechanica.hud.piece." + p.name().toLowerCase(Locale.ROOT)), btn -> {
                piece = p;
                rebuildWidgets();
            }).bounds(x + p.ordinal() * 44, y, 42, 14).build();
            b.active = p != piece && partsOf(p) != null;
            addRenderableWidget(b);
        }
        ExoParts parts = partsOf(piece);
        if (parts == null) {
            return;
        }
        for (int i = 0; i < parts.modules().size(); i++) {
            int code = piece.ordinal() * 100 + i;
            addRenderableWidget(Button.builder(Component.literal("x"), btn -> send(ExoNetwork.Action.REMOVE, code)).bounds(x + 156, rowY(3 + i) - 2, 12, 11).build());
        }
        int urow = 4 + piece.moduleSlots();
        int k = 0;
        for (ExoUpgrade u : ExoUpgrade.values()) {
            if (u.piece() == piece && parts.has(u)) {
                int code = piece.ordinal() * 100 + 50 + u.ordinal();
                addRenderableWidget(Button.builder(Component.literal("x"), btn -> send(ExoNetwork.Action.REMOVE, code)).bounds(x + 156, rowY(urow + k) - 2, 12, 11).build());
            }
            if (u.piece() == piece) {
                k++;
            }
        }
        int shown = 0;
        for (int slot = 0; slot < 36 && shown < 11; slot++) {
            ItemStack s = player().getInventory().getItem(slot);
            if (s.getItem() instanceof ExoPartItem item && fits(item, piece)) {
                int at = slot;
                addRenderableWidget(Button.builder(Component.literal("+"), btn -> send(ExoNetwork.Action.INSTALL, at)).bounds(left() + W - 24, rowY(3 + shown) - 2, 12, 11).build());
                shown++;
            }
        }
    }

    private static boolean fits(ExoPartItem item, ExoPiece p) {
        return item.module() != null ? item.module().pieces().contains(p) : item.upgrade().piece() == p;
    }

    // ------------------------------------------------------------------ configuracoes

    private void settingsButtons() {
        ItemStack chest = ExoStacks.wornChest(player());
        if (chest.isEmpty()) {
            return;
        }
        ExoSettings s = ExoStacks.settings(chest);
        int x = left() + 10;
        int y = top() + TOP + 14;
        for (ExoProfile p : ExoProfile.values()) {
            Button b = Button.builder(Component.translatable("exoarmor.mechanica.profile." + p.id()), btn -> send(ExoNetwork.Action.SET_PROFILE, p.ordinal()))
                    .bounds(x + (p.ordinal() % 3) * 114, y + (p.ordinal() / 3) * 18, 110, 16).build();
            b.active = p != s.profile();
            addRenderableWidget(b);
        }
        int ty = y + 76;
        addRenderableWidget(Button.builder(onOff("night", s.nightVision()), btn -> send(ExoNetwork.Action.NIGHT_VISION, 0)).bounds(x, ty, 166, 16).build());
        addRenderableWidget(Button.builder(onOff("thrusters", s.thrusters()), btn -> send(ExoNetwork.Action.THRUSTERS, 0)).bounds(x + COL, ty, 166, 16).build());
        addRenderableWidget(Button.builder(onOff("repair", s.repair()), btn -> send(ExoNetwork.Action.REPAIR, 0)).bounds(x, ty + 20, 166, 16).build());
        addRenderableWidget(Button.builder(Component.literal("-"), btn -> send(ExoNetwork.Action.MAGNET, s.magnetRange() - 1)).bounds(x + COL, ty + 20, 16, 16).build());
        addRenderableWidget(Button.builder(Component.literal("+"), btn -> send(ExoNetwork.Action.MAGNET, s.magnetRange() + 1)).bounds(x + COL + 150, ty + 20, 16, 16).build());
    }

    private static Component onOff(String key, boolean on) {
        return t("toggle." + key, Component.translatable(on ? "exoarmor.mechanica.ui.on" : "exoarmor.mechanica.ui.off"));
    }

    // ------------------------------------------------------------------ desenho

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        renderTransparentBackground(g);
        frame(g, left(), top(), TOP - 2);
        super.render(g, mouseX, mouseY, partial);
        ItemStack chest = ExoStacks.wornChest(player());
        int x = left() + 10;
        int y = top() + TOP + 4;
        if (chest.isEmpty()) {
            text(g, t("no_chest"), x, y, W - 20, BAD);
            return;
        }
        ExoCondition helmet = ExoStacks.worn(player()).get(ExoPiece.HELMET);
        double fail = helmet == null ? 1.0 : Math.max(0.0, (0.4 - helmet.integrity()) / 0.4);
        List<Line> lines = switch (tab) {
            case STATUS -> status(chest);
            case ENERGY -> energy(chest);
            case MECHANICS -> mechanics(chest);
            case MODULES -> modules();
            case DIAGNOSTICS -> diagnostics(chest);
            case SETTINGS -> settings(chest);
        };
        long noise = player().level().getGameTime() / 8;
        int col = 0;
        int row = 0;
        for (Line l : lines) {
            if (l == Line.BREAK) {
                col++;
                row = 0;
                continue;
            }
            String s = l.text().getString();
            if (fail > 0.0 && l.reading()) { // sensores amassados: leituras falham
                s = scramble(s, fail, noise + row * 31 + col * 7);
            }
            g.drawString(font, font.plainSubstrByWidth(s, l.width() > 0 ? l.width() : 168), x + col * COL + l.indent(), y + row * 11 + l.dy(), l.color(), false);
            if (l.bar() >= 0.0) {
                int bx = x + col * COL + 112;
                int by = y + row * 11 + l.dy() + 2;
                g.fill(bx, by, bx + 52, by + 5, 0xFF1E3130);
                g.fill(bx, by, bx + (int) Math.round(52 * Math.clamp(l.bar(), 0.0, 1.0)), by + 5, l.color());
            }
            row++;
        }
        if (fail > 0.0) {
            right(g, t("sensor_fail").getString(), left() + W - 10, top() + H - 16, BAD);
        }
    }

    private static String scramble(String s, double fail, long seed) {
        java.util.Random r = new java.util.Random(seed);
        StringBuilder b = new StringBuilder(s);
        for (int i = 0; i < b.length(); i++) {
            if (Character.isDigit(b.charAt(i)) && r.nextDouble() < fail * 0.8) {
                b.setCharAt(i, "#?%&".charAt(r.nextInt(4)));
            }
        }
        return b.toString();
    }

    /** Uma linha do painel: texto, cor, barra (0 a 1, ou -1 sem) e se e leitura de sensor. */
    record Line(Component text, int color, double bar, boolean reading, int indent, int dy, int width) {
        static final Line BREAK = new Line(Component.empty(), 0, -1, false, 0, 0, 0);

        static Line of(Component c, int color) {
            return new Line(c, color, -1.0, true, 0, 0, 0);
        }

        static Line head(Component c) {
            return new Line(c, BRASS, -1.0, false, 0, 0, 0);
        }

        static Line bar(Component c, int color, double v) {
            return new Line(c, color, v, true, 0, 0, 108);
        }
    }

    private static String pct(double v) {
        return Math.round(v * 100) + "%";
    }

    private static String f1(double v) {
        return String.format(Locale.ROOT, "%.1f", v);
    }

    private static int health(double v) {
        return v < 0.3 ? BAD : v < 0.6 ? WARN : GOOD;
    }

    private Component pieceName(ExoPiece p) {
        return Component.translatable("exoarmor.mechanica.ui.piece." + p.name().toLowerCase(Locale.ROOT));
    }

    private List<Line> status(ItemStack chest) {
        List<Line> out = new ArrayList<>();
        Map<ExoPiece, ExoCondition> worn = ExoStacks.worn(player());
        List<Component> alerts = alerts(chest, worn);
        out.add(Line.of(t(alerts.isEmpty() ? "state.ok" : "state.alert"), alerts.isEmpty() ? GOOD : WARN));
        out.add(Line.head(t("integrity")));
        for (ExoPiece p : ExoPiece.values()) {
            ExoCondition c = worn.get(p);
            out.add(c == null ? Line.of(Component.literal(pieceName(p).getString() + ": —"), DIM) : Line.bar(Component.literal(pieceName(p).getString()), health(c.integrity()), c.integrity()));
        }
        out.add(Line.head(t("mechanisms")));
        for (ExoPiece p : ExoPiece.values()) {
            ExoCondition c = worn.get(p);
            if (c != null) {
                out.add(Line.bar(Component.literal(pieceName(p).getString()), health(c.mechanism()), c.mechanism()));
            }
        }
        out.add(Line.BREAK);
        out.add(Line.head(t("active")));
        ExoPowerState power = ExoStacks.power(chest);
        for (ExoLoad l : ExoLoad.values()) {
            if (ExoPower.on(power.mask(), l)) {
                out.add(Line.of(Component.literal("• ").append(Component.translatable("exoarmor.mechanica.load." + l.name().toLowerCase(Locale.ROOT))), TEXT));
            }
        }
        ExoLoadout l = ExoStacks.loadout(player());
        ExoSettings s = ExoStacks.settings(chest);
        if (l.thrust() > 0.0) {
            out.add(Line.of(Component.literal("• ").append(t(s.thrusters() ? "sys.thrusters" : "sys.thrusters_off")), s.thrusters() ? TEXT : DIM));
        }
        if (l.magnetRange() > 0.0) {
            out.add(Line.of(Component.literal("• ").append(t("sys.magnet", Math.min((int) l.magnetRange(), s.magnetRange()))), s.magnetRange() > 0 ? TEXT : DIM));
        }
        if (l.autoRepair()) {
            out.add(Line.of(Component.literal("• ").append(t(s.repair() ? "sys.repair" : "sys.repair_off")), s.repair() ? TEXT : DIM));
        }
        out.add(Line.head(t("alerts")));
        if (alerts.isEmpty()) {
            out.add(Line.of(t("none"), DIM));
        }
        alerts.stream().limit(6).forEach(a -> out.add(Line.of(a, BAD)));
        return out;
    }

    private List<Component> alerts(ItemStack chest, Map<ExoPiece, ExoCondition> worn) {
        List<Component> out = new ArrayList<>();
        ExoPowerState power = ExoStacks.power(chest);
        if (ExoStacks.cell(chest) == null) {
            out.add(t("alert.no_battery"));
        } else if (power.charge() < ExoStacks.settings(chest).profile().reserve()) {
            out.add(t("alert.reserve"));
        }
        for (Map.Entry<ExoPiece, ExoCondition> e : worn.entrySet()) {
            if (e.getValue().wrecked()) {
                out.add(t("alert.wrecked", pieceName(e.getKey())));
            } else if (e.getValue().integrity() < 0.15) {
                out.add(t("alert.electronics", pieceName(e.getKey())));
            }
            if (e.getValue().seized()) {
                out.add(t("alert.seized", pieceName(e.getKey())));
            }
        }
        ExoMechState mech = ExoStacks.mech(chest);
        for (ExoPiece p : worn.keySet()) {
            if (mech.kelvinOf(p.ordinal()) > ExoActuators.DERATE_START) {
                out.add(t("alert.hot", pieceName(p)));
            }
        }
        ExoThrusters.State th = ExoStacks.thrust(chest);
        if (th.locked()) {
            out.add(t("alert.thrust_locked"));
        }
        return out;
    }

    private List<Line> energy(ItemStack chest) {
        List<Line> out = new ArrayList<>();
        ExoCell cell = ExoStacks.cell(chest);
        ExoPowerState power = ExoStacks.power(chest);
        ExoLoadout l = ExoStacks.loadout(player());
        out.add(Line.head(t("battery")));
        if (cell == null) {
            out.add(Line.of(t("alert.no_battery"), BAD));
        } else {
            double soc = Battery.stateOfCharge(cell.tier().spec(), cell.state());
            out.add(Line.of(Component.translatable("block.mechanica." + com.mechanica.electrical.minecraft.BatteryBlock.id(cell.tier())), TEXT));
            out.add(Line.bar(t("charge", pct(soc)), health(soc), soc));
            out.add(Line.of(t("stored", Math.round(cell.state().storedJoules() / 1000), Math.round(cell.tier().spec().capacityJoules() * cell.charge().health() / 1000)), DIM));
            out.add(Line.bar(t("battery_health", pct(cell.charge().health())), health(cell.charge().health()), cell.charge().health()));
            out.add(Line.of(t("available", Math.round(Battery.maxDischargePower(cell.tier().spec(), cell.state()))), TEXT));
        }
        out.add(Line.of(t("consumed", Math.round(power.watts())), TEXT));
        out.add(Line.of(t("regen", Math.round(power.regen())), GOOD));
        out.add(Line.of(t("reserve", pct(ExoStacks.settings(chest).profile().reserve())), DIM));
        out.add(Line.BREAK);
        out.add(Line.head(t("distribution")));
        double electronics = 0.0;
        for (ExoLoad load : ExoLoad.values()) {
            if (ExoPower.on(power.mask(), load)) {
                double w = load == ExoLoad.PROCESSOR ? l.processorWatts() : load == ExoLoad.HUD ? l.visorWatts() : load.watts();
                electronics += w;
                out.add(new Line(Component.literal(Component.translatable("exoarmor.mechanica.load." + load.name().toLowerCase(Locale.ROOT)).getString() + ": " + f1(w) + " W"), DIM, -1, true, 6, 0, 0));
            }
        }
        out.add(Line.of(t("dist.electronics", Math.round(electronics)), TEXT));
        out.add(Line.of(t("dist.actuators", Math.round(Math.max(0.0, power.watts() - electronics - power.modules()))), TEXT));
        out.add(Line.of(t("dist.modules", Math.round(power.modules())), TEXT));
        if (l.auxCapacity() > 0.0) {
            double aux = ExoStacks.aux(chest) / l.auxCapacity();
            out.add(Line.bar(t("aux", pct(aux)), health(aux), aux));
        }
        if (l.thrust() > 0.0) {
            double cap = ExoStacks.thrust(chest).capacitor() / ExoThrusters.capacity(l.thrust());
            out.add(Line.bar(t("capacitor", pct(cap)), health(cap), cap));
        }
        double fly = ExoStacks.mech(chest).flywheel() / com.mechanica.exoarmor.mechanics.ExoFlywheel.CAPACITY;
        out.add(Line.bar(t("flywheel", pct(fly)), GOOD, fly));
        return out;
    }

    private List<Line> mechanics(ItemStack chest) {
        List<Line> out = new ArrayList<>();
        ExoMechState mech = ExoStacks.mech(chest);
        ExoLoadout l = ExoStacks.loadout(player());
        Map<ExoPiece, ExoCondition> worn = ExoStacks.worn(player());
        out.add(Line.of(t("mech.power", Math.round(mech.watts())), TEXT));
        out.add(Line.bar(t("mech.legs", pct(mech.legs())), health(mech.legs()), mech.legs()));
        out.add(Line.bar(t("mech.arms", pct(mech.arms())), GOOD, mech.arms()));
        out.add(Line.head(t("joints")));
        for (ExoJoint j : ExoJoint.values()) {
            if (!worn.containsKey(j.piece())) {
                continue;
            }
            boolean peak = mech.joint() == j.ordinal();
            String now = peak ? "  " + f1(mech.torque()) + " N·m " + Math.round(mech.rpm()) + " rpm" : "";
            out.add(Line.of(Component.literal(Component.translatable("exoarmor.mechanica.joint." + j.name().toLowerCase(Locale.ROOT)).getString() + " "
                    + Math.round(j.ratedTorque() * l.torque(j)) + " N·m" + now), peak ? TEXT : DIM));
        }
        out.add(Line.BREAK);
        out.add(Line.head(t("efficiency")));
        for (ExoPiece p : ExoPiece.values()) {
            ExoCondition c = worn.get(p);
            if (c == null || p == ExoPiece.HELMET || p == ExoPiece.CHESTPLATE) {
                continue;
            }
            double eff = ExoActuators.wornEfficiency(l.motorEfficiency(p), c);
            out.add(Line.bar(Component.literal(pieceName(p).getString() + " " + pct(eff)), health((eff - 0.48) / 0.4), eff));
        }
        out.add(Line.head(t("formula")));
        out.add(new Line(Component.literal("P = T × 2π × RPM / 60"), DIM, -1, false, 0, 0, 0));
        if (mech.joint() >= 0) {
            double p = ExoActuators.power(mech.torque(), mech.rpm());
            out.add(Line.of(Component.literal(f1(mech.torque()) + " × 2π × " + Math.round(mech.rpm()) + " / 60 = " + Math.round(p) + " W"), TEXT));
        }
        return out;
    }

    private List<Line> modules() {
        List<Line> out = new ArrayList<>();
        ExoParts parts = partsOf(piece);
        out.add(new Line(Component.empty(), TEXT, -1, false, 0, 0, 0)); // linha dos botoes das pecas
        out.add(new Line(Component.empty(), TEXT, -1, false, 0, 0, 0));
        if (parts == null) {
            out.add(Line.of(t("not_worn", pieceName(piece)), DIM));
            return out;
        }
        out.add(Line.head(t("slots", parts.modules().size(), piece.moduleSlots())));
        for (int i = 0; i < piece.moduleSlots(); i++) {
            if (i < parts.modules().size()) {
                ExoModule m = parts.modules().get(i);
                String watts = m.watts() > 0.0 ? " · " + Math.round(m.watts()) + " W" : "";
                out.add(new Line(Component.literal(Component.translatable("item.mechanica." + m.id()).getString().replaceFirst("^[^:]*: ", "") + " · " + Math.round(m.massKg()) + " kg" + watts), TEXT, -1, false, 0, 0, 150));
            } else {
                out.add(new Line(t("free_slot"), DIM, -1, false, 0, 0, 150));
            }
        }
        out.add(Line.head(t("parts")));
        for (ExoUpgrade u : ExoUpgrade.values()) {
            if (u.piece() == piece) {
                String name = Component.translatable("item.mechanica." + u.id()).getString().replaceFirst("^[^:]*: ", "");
                out.add(new Line(Component.literal((parts.has(u) ? "✔ " : "· ") + name), parts.has(u) ? GOOD : DIM, -1, false, 0, 0, 150));
            }
        }
        out.add(Line.BREAK);
        out.add(new Line(Component.empty(), TEXT, -1, false, 0, 0, 0));
        out.add(new Line(Component.empty(), TEXT, -1, false, 0, 0, 0));
        out.add(Line.head(t("inventory")));
        int shown = 0;
        for (int slot = 0; slot < 36 && shown < 11; slot++) {
            ItemStack s = player().getInventory().getItem(slot);
            if (s.getItem() instanceof ExoPartItem item && fits(item, piece)) {
                ExoParts.Problem why = item.module() != null ? parts.check(piece, item.module()) : parts.check(piece, item.upgrade());
                String name = s.getHoverName().getString().replaceFirst("^[^:]*: ", "") + (s.getCount() > 1 ? " ×" + s.getCount() : "");
                out.add(new Line(Component.literal(name), why == null ? TEXT : DIM, -1, false, 0, 0, 140));
                shown++;
            }
        }
        if (shown == 0) {
            out.add(Line.of(t("none_fits"), DIM));
        }
        return out;
    }

    private List<Line> diagnostics(ItemStack chest) {
        List<Line> out = new ArrayList<>();
        Map<ExoPiece, ExoCondition> worn = ExoStacks.worn(player());
        ExoMechState mech = ExoStacks.mech(chest);
        out.add(Line.head(t("temperature")));
        for (ExoPiece p : worn.keySet()) {
            float k = mech.kelvinOf(p.ordinal());
            if (k > 0.0F && p != ExoPiece.HELMET && p != ExoPiece.CHESTPLATE) {
                out.add(Line.of(t("temp.motors", pieceName(p), Math.round(k - 273.15F)), k > ExoActuators.DERATE_START ? BAD : TEXT));
            }
        }
        ExoCell cell = ExoStacks.cell(chest);
        if (cell != null) {
            out.add(Line.of(t("temp.battery", Math.round(cell.state().temperatureKelvin() - 273.15)), TEXT));
        }
        ExoLoadout l = ExoStacks.loadout(player());
        if (l.thrust() > 0.0) {
            ExoThrusters.State th = ExoStacks.thrust(chest);
            out.add(Line.of(t("temp.thrusters", Math.round(th.kelvin() - 273.15), Math.round(th.seconds())), th.locked() ? BAD : th.kelvin() > ExoThrusters.WARN_KELVIN ? WARN : TEXT));
        }
        out.add(Line.head(t("environment")));
        Player p = player();
        float biome = p.level().getBiome(p.blockPosition()).value().getBaseTemperature();
        out.add(Line.of(t("env.air", Math.round(biome * 25.0F)), DIM));
        out.add(Line.of(t("env.light", p.level().getMaxLocalRawBrightness(p.blockPosition()), p.getBlockY()), DIM));
        if (l.advancedSensor()) {
            int hostile = p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(16.0), en -> en instanceof net.minecraft.world.entity.monster.Enemy && en.isAlive()).size();
            out.add(Line.of(t("env.hostiles", hostile), hostile > 0 ? BAD : DIM));
        }
        out.add(Line.BREAK);
        out.add(Line.head(t("maintenance")));
        int needs = 0;
        for (Map.Entry<ExoPiece, ExoCondition> e : worn.entrySet()) {
            ExoCondition c = e.getValue();
            if (c.integrity() < 0.5) {
                out.add(Line.of(t("need.plates", pieceName(e.getKey()), pct(c.integrity())), c.integrity() < 0.15 ? BAD : WARN));
                needs++;
            }
            if (c.mechanism() < 0.5) {
                out.add(Line.of(t("need.mechanism", pieceName(e.getKey()), pct(c.mechanism())), c.seized() ? BAD : WARN));
                needs++;
            }
        }
        if (cell != null && cell.charge().health() < 0.8) {
            out.add(Line.of(t("need.battery", pct(cell.charge().health())), WARN));
            needs++;
        }
        if (needs == 0) {
            out.add(Line.of(t("need.none"), GOOD));
        }
        out.add(Line.head(t("faults")));
        List<Component> alerts = alerts(chest, worn);
        if (alerts.isEmpty()) {
            out.add(Line.of(t("none"), DIM));
        }
        alerts.stream().limit(5).forEach(a -> out.add(Line.of(a, BAD)));
        return out;
    }

    private List<Line> settings(ItemStack chest) {
        List<Line> out = new ArrayList<>();
        ExoSettings s = ExoStacks.settings(chest);
        out.add(Line.head(t("profiles")));
        for (int i = 0; i < 4; i++) {
            out.add(new Line(Component.empty(), TEXT, -1, false, 0, 0, 0));
        }
        out.add(new Line(t("profile_info", Component.translatable("exoarmor.mechanica.profile." + s.profile().id()), pct(s.profile().reserve()), pct(s.profile().actuators())), TEXT, -1, false, 0, 0, 336));
        out.add(new Line(t("profile_note"), DIM, -1, false, 0, 0, 336));
        out.add(new Line(Component.empty(), TEXT, -1, false, 0, 0, 0));
        out.add(new Line(Component.empty(), TEXT, -1, false, 0, 0, 0));
        out.add(new Line(t("magnet_range", s.magnetRange()), TEXT, -1, false, COL + 22, 10, 120));
        return out;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (ExoHud.MENU.matches(key, scan)) {
            onClose();
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }
}

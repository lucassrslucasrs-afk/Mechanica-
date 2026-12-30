package com.mechanica.client.structure;

import org.lwjgl.glfw.GLFW;
import net.minecraft.client.KeyMapping;
import com.mechanica.client.ClientConfig;
import com.mechanica.registry.ModInstruments;
import com.mechanica.structures.entity.StructureEntity;
import com.mechanica.structures.vehicle.Joint;
import com.mechanica.structures.vehicle.Limbs;
import com.mechanica.structures.vehicle.FlightReading;
import com.mechanica.structures.vehicle.GearReading;
import com.mechanica.structures.vehicle.Instruments;
import com.mechanica.structures.vehicle.Tire;
import com.mechanica.structures.vehicle.VehicleKind;
import com.mechanica.structures.vehicle.VehicleState;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mechanica.registry.Ids;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;

/**
 * Painel de quem esta sentado num veiculo. Normalmente pequeno: velocidade, marcha, combustivel ou bateria e giro,
 * mais o que estiver dando problema. Segurando a tecla da lista de jogadores (Tab) mostra tudo. Bussola a direita,
 * avisos embaixo. Entra deslizando, e os numeros e barras andam suaves em vez de pular.
 */
final class VehicleHud {
    private static final ResourceLocation ICONS = Ids.id("textures/gui/hud_icons.png");
    private static final ResourceLocation DIAL = Ids.id("textures/gui/hud_compass.png");
    private static final int SHEET_W = 160;
    private static final int SHEET_H = 32;
    private static final int ICON = 10;
    private static final int PER_ROW = 16;
    private static final int MARGIN = 6;
    private static final int PAD = 4;
    private static final int ROW = 12;
    private static final int BAR = 5;
    private static final int GAP = 3;
    private static final int TEXT_X = PAD + ICON + 4;
    private static final int MIN_WIDTH = 104;
    /** Largura fixa do painel pequeno. */
    private static final int SMALL_WIDTH = 92;
    /** No painel pequeno, a barra vai ao lado do icone, e o numero na ponta. */
    private static final int SMALL_ROW = 11;
    private static final int WARN_WIDTH = 170;
    private static final int MOST_WARNINGS = 2;
    private static final int DIAL_SIZE = 36;
    private static final int EFFECT_ROW = 26;
    private static final int NORMAL = 0xFFFFFF;
    private static final int DIM = 0xB8C4D4;
    private static final int ALERT = 0xFF5555;
    private static final int ACTIVE = 0x7FE0A0;
    private static final int STARTING = 0xF2C230;
    private static final int FUEL = 0xF2C230;
    private static final int CHARGE = 0x6CD86C;
    private static final int LOAD = 0x5AA8F0;
    private static final int GLASS_TOP = 0x2C3D54;
    private static final int GLASS_BOTTOM = 0x121A26;
    private static final int RED_TOP = 0x5C1C1C;
    private static final int RED_BOTTOM = 0x260A0A;
    private static final double LOW_FUEL = 0.1;
    /** Perto demais do estol. */
    private static final double SLOW = 1.1;
    /** Mais alto que isto o painel nao mede (m). */
    private static final double FAR = 35.0;
    private static final double RED_LINE = 0.95;
    /** Folgado, o chassi nao aparece no painel. */
    private static final double SHOWN_STRAIN = 0.3;
    private static final double MOST_SHOWN = 9.99;
    /** Freios mais frios que isto nao aparecem. */
    private static final double WARM = 0.25;
    /** Quanto os numeros correm atras do valor de verdade, por segundo. */
    private static final double FOLLOW = 9.0;
    /** Quanto o painel leva para entrar (s). */
    private static final double ENTER = 0.25;

    enum Icon { CAR, PLANE, BOAT, SPEED, HEADING, THROTTLE, FUEL, CLOCK, BATTERY, POWER, REVS, HEAT, GEAR, LOCK, PARK,
        FRAME, SPRING, AIR, OIL, TIRE, BRAKE, ARM, WARNING, ALTITUDE, CLIMB, HORIZON, DEPTH, WING, AUTOPILOT, GROUND }

    /** Uma linha de cartao; bar NaN = sem barra. */
    private record Line(Icon icon, Component text, int color, double bar, int barColor) {
        Line(Icon icon, Component text, int color) {
            this(icon, text, color, Double.NaN, 0);
        }

        int height() {
            return Double.isNaN(bar) ? ROW : ROW + BAR;
        }
    }

    private static final Map<String, Double> SHOWN = new HashMap<>();
    private static StructureEntity riding;
    private static double appear;
    private static double step;

    private VehicleHud() {}

    static void render(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui || mc.player == null || !(mc.player.getVehicle() instanceof StructureEntity entity)
                || entity.instruments() == null) {
            riding = null;
            return;
        }
        step = Math.min(0.25, delta.getRealtimeDeltaTicks() / 20.0);
        if (entity != riding) {
            riding = entity;
            appear = 0.0;
            SHOWN.clear();
        }
        appear = Math.min(1.0, appear + step / ENTER);
        float fade = (float) (appear * appear * (3.0 - 2.0 * appear));
        Instruments i = entity.instruments();
        boolean full = mc.options.keyPlayerList.isDown() || ClientConfig.HUD_FULL.getAsBoolean();
        double depth = Math.max(0.0, entity.waterLevel() - entity.getBoundingBox().maxY);
        int slide = Math.round((1.0F - fade) * -16.0F);
        RenderSystem.enableBlend();
        if (full) {
            List<List<Line>> cards = cards(i, depth);
            int width = MIN_WIDTH;
            for (List<Line> card : cards) {
                for (Line l : card) {
                    width = Math.max(width, TEXT_X + mc.font.width(l.text) + PAD);
                }
            }
            int y = MARGIN;
            for (List<Line> card : cards) {
                if (!card.isEmpty()) {
                    y = card(graphics, mc, card, MARGIN + slide, y, width, fade, GLASS_TOP, GLASS_BOTTOM) + GAP;
                }
            }
        } else {
            small(graphics, mc, i, depth, MARGIN + slide, MARGIN, fade);
        }
        int top = MARGIN + EFFECT_ROW * (int) Math.min(2, mc.player.getActiveEffects().stream().map(e -> e.getEffect().value().isBeneficial()).distinct().count());
        int right = graphics.guiWidth() - MARGIN - slide;
        int below = ClientConfig.HUD_HEADING.getAsBoolean() ? compass(graphics, mc, right - DIAL_SIZE, top, ease("heading", i.headingDegrees(), true), fade) : top - GAP * 2;
        List<Line> arms = ClientConfig.HUD_JOINTS.getAsBoolean() ? arms(entity, full) : List.of();
        if (!arms.isEmpty()) {
            int w = full ? MIN_WIDTH : 0;
            for (Line l : arms) {
                w = Math.max(w, TEXT_X + mc.font.width(l.text) + PAD);
            }
            card(graphics, mc, arms, right - w, below + GAP * 2, w, fade, GLASS_TOP, GLASS_BOTTOM);
        }
        if (ClientConfig.HUD_ALERTS.getAsBoolean()) {
            warnings(graphics, mc, i, MARGIN + slide, fade);
        }
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
    }

    /** O valor que o painel mostra corre atras do de verdade; angulos pelo caminho mais curto. */
    private static double ease(String key, double target, boolean angle) {
        if (!Double.isFinite(target)) {
            return target;
        }
        Double was = SHOWN.get(key);
        double now;
        if (was == null || !Double.isFinite(was)) {
            now = target;
        } else {
            double gap = angle ? Math.IEEEremainder(target - was, 360.0) : target - was;
            now = was + gap * (1.0 - Math.exp(-FOLLOW * step));
        }
        SHOWN.put(key, now);
        return now;
    }

    private static double ease(String key, double target) {
        return ease(key, target, false);
    }

    private static int argb(int rgb, float alpha) {
        return Math.max(5, Math.round(alpha * 255.0F)) << 24 | rgb & 0xFFFFFF;
    }

    /** Opacidade do vidro, a escolhida pelo jogador. */
    private static float glass(float fade) {
        return (float) (ClientConfig.HUD_OPACITY.getAsDouble() * fade);
    }

    /** Um cartao de vidro com cantos arredondados; devolve onde ele acaba. */
    private static int card(GuiGraphics g, Minecraft mc, List<Line> lines, int x, int y, int width, float fade, int topColor, int bottomColor) {
        int height = PAD * 2 - 2;
        for (Line l : lines) {
            height += l.height();
        }
        glassBox(g, x, y, width, height, fade, topColor, bottomColor);
        int at = y + PAD;
        for (Line l : lines) {
            icon(g, l.icon, x + PAD, at, fade);
            g.drawString(mc.font, l.text, x + TEXT_X, at + 1, argb(l.color, fade));
            if (!Double.isNaN(l.bar)) {
                int left = x + TEXT_X;
                int full = width - TEXT_X - PAD - 2;
                int bar = at + ROW - 1;
                g.fill(left, bar, left + full, bar + 3, argb(0x000000, 0.45F * fade));
                int done = (int) Math.round(full * Math.max(0.0, Math.min(1.0, l.bar)));
                g.fillGradient(left, bar, left + done, bar + 3, argb(l.barColor, fade), argb(darker(l.barColor), fade));
            }
            at += l.height();
        }
        return y + height;
    }

    private static int darker(int rgb) {
        return (rgb >> 16 & 0xFF) * 3 / 4 << 16 | (rgb >> 8 & 0xFF) * 3 / 4 << 8 | (rgb & 0xFF) * 3 / 4;
    }

    private static void glassBox(GuiGraphics g, int x, int y, int w, int h, float fade, int topColor, int bottomColor) {
        float a = glass(fade);
        int top = argb(topColor, a);
        int bottom = argb(bottomColor, a);
        g.fillGradient(x + 2, y, x + w - 2, y + h, top, bottom);
        g.fillGradient(x + 1, y + 1, x + 2, y + h - 1, top, bottom);
        g.fillGradient(x + w - 2, y + 1, x + w - 1, y + h - 1, top, bottom);
        g.fillGradient(x, y + 2, x + 1, y + h - 2, top, bottom);
        g.fillGradient(x + w - 1, y + 2, x + w, y + h - 2, top, bottom);
        g.fill(x + 2, y, x + w - 2, y + 1, argb(0xFFFFFF, 0.18F * fade));
    }

    private static void icon(GuiGraphics g, Icon icon, int x, int y, float fade) {
        if (icon == null) {
            return;
        }
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, fade);
        int n = icon.ordinal();
        g.blit(ICONS, x, y, n % PER_ROW * ICON, n / PER_ROW * ICON, ICON, ICON, SHEET_W, SHEET_H);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
    }

    /** Bussola: o veiculo sempre aponta para cima e os pontos cardeais giram em volta. */
    private static int compass(GuiGraphics g, Minecraft mc, int x, int y, double heading, float fade) {
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, glass(fade) + 0.15F * fade);
        g.blit(DIAL, x, y, 0, 0, DIAL_SIZE, DIAL_SIZE, DIAL_SIZE, DIAL_SIZE);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        double cx = x + DIAL_SIZE / 2.0;
        double cy = y + DIAL_SIZE / 2.0;
        String[] marks = Component.translatable("vehicle.mechanica.hud.compass").getString().split(",");
        for (int k = 0; k < 8; k++) {
            double a = Math.toRadians(45.0 * k - heading);
            if (k % 2 == 0 && marks.length == 4) {
                int px = (int) Math.round(cx + Math.sin(a) * 11.5);
                int py = (int) Math.round(cy - Math.cos(a) * 11.5);
                g.drawCenteredString(mc.font, marks[k / 2], px, py - 4, argb(k == 0 ? ALERT : NORMAL, fade));
            } else {
                int px = (int) Math.round(cx + Math.sin(a) * 13.0);
                int py = (int) Math.round(cy - Math.cos(a) * 13.0);
                g.fill(px, py, px + 1, py + 1, argb(DIM, fade));
            }
        }
        icon(g, Icon.HEADING, (int) cx - ICON / 2, (int) cy - ICON / 2, fade);
        String deg = Math.round((heading % 360.0 + 360.0) % 360.0) % 360 + "°";
        g.drawCenteredString(mc.font, deg, (int) cx, y + DIAL_SIZE + 2, argb(NORMAL, fade));
        return y + DIAL_SIZE + 2 + mc.font.lineHeight;
    }

    /** Cada aviso num cartao vermelho, de baixo para cima: o titulo e, embaixo, o que fazer. */
    private static void warnings(GuiGraphics g, Minecraft mc, Instruments i, int x, float fade) {
        List<VehicleState.Warning> on = new ArrayList<>();
        for (VehicleState.Warning w : VehicleState.Warning.values()) {
            if (i.warnings().contains(w)) {
                on.add(w);
            }
        }
        int bottom = g.guiHeight() - MARGIN - 40;
        int shown = 0;
        for (VehicleState.Warning w : on) {
            if (shown++ == MOST_WARNINGS) {
                g.drawString(mc.font, "+" + (on.size() - MOST_WARNINGS), x + PAD, bottom - mc.font.lineHeight, argb(ALERT, fade));
                break;
            }
            String text = Component.translatable("vehicle.mechanica.warning." + w.name().toLowerCase(Locale.ROOT), VehicleInput.ENGINE.getTranslatedKeyMessage()).getString();
            int cut = text.indexOf(':');
            String title = cut < 0 ? text : text.substring(0, cut);
            String rest = cut < 0 ? "" : text.substring(cut + 1).trim();
            if (!rest.isEmpty()) {
                rest = Character.toUpperCase(rest.charAt(0)) + rest.substring(1);
            }
            List<FormattedCharSequence> detail = rest.isEmpty() || shown > 1 ? List.of() : mc.font.split(Component.literal(rest), WARN_WIDTH - TEXT_X - PAD);
            int width = Math.min(WARN_WIDTH, Math.max(TEXT_X + mc.font.width(title) + PAD, detail.stream().mapToInt(d -> TEXT_X + mc.font.width(d) + PAD).max().orElse(0)));
            int height = PAD * 2 + ROW + detail.size() * (mc.font.lineHeight + 1) - 2;
            int y = bottom - height;
            glassBox(g, x, y, width, height, fade, RED_TOP, RED_BOTTOM);
            g.fill(x, y + 2, x + 1, y + height - 2, argb(ALERT, fade));
            icon(g, Icon.WARNING, x + PAD, y + PAD, fade);
            g.drawString(mc.font, title, x + TEXT_X, y + PAD + 1, argb(ALERT, fade));
            int at = y + PAD + ROW;
            for (FormattedCharSequence d : detail) {
                g.drawString(mc.font, d, x + TEXT_X, at, argb(NORMAL, fade));
                at += mc.font.lineHeight + 1;
            }
            bottom = y - GAP;
        }
    }

    /** Uma linha do painel pequeno: icone, barra opcional e o numero alinhado a direita. */
    private record Small(Icon icon, String left, String right, int color, double bar, int barColor) {}

    /** O painel pequeno: so o que se olha dirigindo, e o resto so quando passa do limite. */
    private static void small(GuiGraphics g, Minecraft mc, Instruments i, double depth, int x, int y, float fade) {
        List<Small> rows = new ArrayList<>();
        GearReading gears = i.gears();
        String gear = gears.gear() > 0 ? (gears.automatic() ? "A" : "M") + gears.gear() : "";
        boolean slow = i.flight().shown() && i.flight().height() > 1.0 && i.airspeed() < SLOW * i.flight().stall();
        String state = i.state() == VehicleState.READY || i.state() == VehicleState.OPERATING ? "" : Component.translatable(i.state().translationKey()).getString();
        String speed = String.format(Locale.ROOT, "%.0f km/h", Math.abs(ease("speed", 3.6 * i.airspeed())));
        // parado ou ligando: o estado a esquerda e a velocidade na ponta; andando: velocidade e marcha
        boolean showSpeed = ClientConfig.HUD_SPEED.getAsBoolean();
        if (showSpeed || !state.isEmpty()) {
            rows.add(state.isEmpty() ? new Small(kindIcon(i.kind()), speed, gear, slow ? ALERT : NORMAL, Double.NaN, 0)
                    : new Small(kindIcon(i.kind()), state, showSpeed ? speed : "", stateColor(i.state()), Double.NaN, 0));
        }
        boolean high = ClientConfig.HUD_ALTITUDE.getAsBoolean();
        if (high && i.flight().shown()) {
            rows.add(new Small(Icon.GROUND, String.format(Locale.ROOT, i.flight().height() >= FAR ? "> %.0f m" : "%.0f m", Math.min(FAR, ease("height", i.flight().height()))), "", NORMAL, Double.NaN, 0));
        } else if (high && !i.kind().drives()) {
            rows.add(new Small(Icon.ALTITUDE, String.format(Locale.ROOT, "%.0f m", ease("altitude", i.altitude())), String.format(Locale.ROOT, "%+.1f m/s", ease("climb", i.climb())), NORMAL, Double.NaN, 0));
        }
        if (i.kind() == VehicleKind.SUBMARINE && ClientConfig.HUD_ALTITUDE.getAsBoolean()) {
            rows.add(new Small(Icon.DEPTH, String.format(Locale.ROOT, "%.1f m", ease("depth", depth)), "", NORMAL, Double.NaN, 0));
        }
        if (!Double.isNaN(i.fuel()) && ClientConfig.HUD_FUEL.getAsBoolean()) {
            double f = ease("fuel", i.fuel());
            rows.add(new Small(Icon.FUEL, "", Math.round(100.0 * f) + "%", f < LOW_FUEL ? ALERT : NORMAL, f, f < LOW_FUEL ? ALERT : FUEL));
        }
        if (!Double.isNaN(i.charge()) && ClientConfig.HUD_FUEL.getAsBoolean()) {
            double c = ease("charge", i.charge());
            rows.add(new Small(Icon.BATTERY, "", Math.round(100.0 * c) + "%", c < LOW_FUEL ? ALERT : NORMAL, c, c < LOW_FUEL ? ALERT : CHARGE));
        }
        if (!Double.isNaN(i.revs()) && ClientConfig.HUD_ENGINE.getAsBoolean()) {
            double r = ease("revs", i.revs());
            boolean red = i.revs() > RED_LINE;
            rows.add(new Small(Icon.REVS, "", String.valueOf(Math.round(r * Instruments.MAX_RPM)), red ? ALERT : NORMAL, r, red ? ALERT : r > 0.8 ? STARTING : ACTIVE));
        }
        // o resto so aparece quando pede atencao
        if (i.warnings().contains(VehicleState.Warning.HOT_ENGINE)) {
            rows.add(new Small(Icon.HEAT, Math.round(i.engineCelsius()) + " °C", "", ALERT, Double.NaN, 0));
        }
        if (gears.released()) {
            rows.add(new Small(Icon.GEAR, Component.translatable("vehicle.mechanica.hud.clutch").getString(), "", ALERT, Double.NaN, 0));
        }
        if (gears.parked()) {
            rows.add(new Small(Icon.PARK, Component.translatable("vehicle.mechanica.hud.parked").getString(), "", ALERT, Double.NaN, 0));
        }
        if (gears.locked()) {
            rows.add(new Small(Icon.LOCK, Component.translatable("vehicle.mechanica.hud.locked").getString(), "", ACTIVE, Double.NaN, 0));
        }
        if (i.kind() == VehicleKind.CRAFT && !Double.isNaN(i.course())) {
            rows.add(new Small(Icon.AUTOPILOT, Math.round(i.course()) + "°", "", ACTIVE, Double.NaN, 0));
        }
        if ((i.kind().drives() || i.kind() == VehicleKind.AIRPLANE) && i.strain() > 1.0) {
            rows.add(new Small(i.kind() == VehicleKind.AIRPLANE ? Icon.WING : Icon.FRAME, "", Math.round(100.0 * i.strain()) + "%", ALERT, 1.0, ALERT));
        }
        if (i.warnings().contains(VehicleState.Warning.HOT_BRAKES)) {
            rows.add(new Small(Icon.BRAKE, "", Math.round(100.0 * i.brakes()) + "%", ALERT, i.brakes(), ALERT));
        }
        if (rows.isEmpty()) {
            return;
        }
        int height = PAD * 2 - 2 + rows.size() * SMALL_ROW;
        glassBox(g, x, y, SMALL_WIDTH, height, fade, GLASS_TOP, GLASS_BOTTOM);
        int at = y + PAD;
        for (Small r : rows) {
            icon(g, r.icon, x + PAD, at - 1, fade);
            int left = x + TEXT_X;
            int end = x + SMALL_WIDTH - PAD;
            if (!r.right.isEmpty()) {
                g.drawString(mc.font, r.right, end - mc.font.width(r.right), at, argb(Double.isNaN(r.bar) ? DIM : r.color, fade));
                end -= mc.font.width(r.right) + 3;
            }
            if (!Double.isNaN(r.bar)) {
                int bar = at + 3;
                g.fill(left, bar, end, bar + 3, argb(0x000000, 0.45F * fade));
                int done = (int) Math.round((end - left) * Math.max(0.0, Math.min(1.0, r.bar)));
                g.fillGradient(left, bar, left + done, bar + 3, argb(r.barColor, fade), argb(darker(r.barColor), fade));
            } else {
                g.drawString(mc.font, r.left, left, at, argb(r.color, fade));
            }
            at += SMALL_ROW;
        }
    }

    /** As setas do teclado tem nomes compridos demais para o painel. */
    private static Component shortName(KeyMapping key) {
        return switch (key.getKey().getValue()) {
            case GLFW.GLFW_KEY_UP -> Component.literal("↑");
            case GLFW.GLFW_KEY_DOWN -> Component.literal("↓");
            case GLFW.GLFW_KEY_RIGHT -> Component.literal("→");
            case GLFW.GLFW_KEY_LEFT -> Component.literal("←");
            default -> key.getTranslatedKeyMessage();
        };
    }

    /** Que teclas mexem em cada junta, e o angulo dela. */
    private static List<Line> arms(StructureEntity entity, boolean full) {
        Limbs limbs = entity.replica() == null ? null : entity.replica().limbs();
        if (limbs == null) {
            return List.of();
        }
        List<Line> out = new ArrayList<>();
        for (int j = 0; j < limbs.joints().size(); j++) {
            Joint k = limbs.joints().get(j);
            double raw = k.kind().slides() ? 100.0 * limbs.angle(j) : Math.toDegrees(Math.IEEEremainder(limbs.angle(j), 2.0 * Math.PI));
            long degrees = Math.round(ease("joint" + j, raw, !k.kind().slides()));
            if (!full) { // so o angulo; as teclas aparecem segurando Tab
                out.add(new Line(k.kind().steered() ? Icon.FRAME : Icon.ARM, Component.literal(degrees + (k.kind().slides() ? " cm" : "°")), NORMAL));
                continue;
            }
            out.add(new Line(k.kind().steered() ? Icon.FRAME : Icon.ARM, k.kind().steered() ? Component.translatable("vehicle.mechanica.joint.bend", degrees)
                    : Component.translatable("vehicle.mechanica.joint.hud." + k.kind().name().toLowerCase(Locale.ROOT), degrees, shortName(VehicleInput.ARMS.get(2 * k.channel())), shortName(VehicleInput.ARMS.get(2 * k.channel() + 1))), NORMAL));
        }
        return out;
    }

    private static Icon kindIcon(VehicleKind kind) {
        return switch (kind) {
            case AIRPLANE, CRAFT, HELICOPTER, AIRSHIP -> Icon.PLANE;
            case BOAT, SUBMARINE -> Icon.BOAT;
            default -> Icon.CAR;
        };
    }

    private static int stateColor(VehicleState state) {
        return switch (state.name()) {
            case "READY", "OPERATING" -> ACTIVE;
            case "STARTING" -> STARTING;
            default -> DIM;
        };
    }

    private static Component minutes(double m) {
        return Component.translatable("vehicle.mechanica.hud.left", String.format(Locale.ROOT, m < 10.0 ? "%.1f" : "%.0f", m));
    }

    /** Os cartoes da esquerda: situacao, voo ou mergulho, energia, motor e marchas, chassi. */
    private static List<List<Line>> cards(Instruments i, double depth) {
        List<Line> status = new ArrayList<>();
        List<Line> flight = new ArrayList<>();
        List<Line> energy = new ArrayList<>();
        List<Line> engine = new ArrayList<>();
        List<Line> body = new ArrayList<>();
        MutableComponent kind = Component.translatable("vehicle.mechanica.kind." + i.kind().name().toLowerCase(Locale.ROOT)).append(": ");
        status.add(new Line(kindIcon(i.kind()), kind.append(Component.translatable(i.state().translationKey()).withColor(stateColor(i.state()))), NORMAL));
        boolean slow = i.flight().shown() && i.flight().height() > 1.0 && i.airspeed() < SLOW * i.flight().stall();
        status.add(new Line(Icon.SPEED, Component.literal(String.format(Locale.ROOT, "%.0f km/h", Math.abs(ease("speed", 3.6 * i.airspeed())))), slow ? ALERT : NORMAL));
        status.add(reading(Icon.HEADING, ModInstruments.COMPASS.get().translationKey(), "%.0f°", (ease("heading", i.headingDegrees(), true) % 360.0 + 360.0) % 360.0));
        double throttle = ease("throttle", i.throttle());
        status.add(new Line(Icon.THROTTLE, Component.translatable(ModInstruments.THROTTLE.get().translationKey()).append(String.format(Locale.ROOT, ": %.0f%%", 100.0 * throttle)), NORMAL, throttle, LOAD));
        status.add(reading(Icon.POWER, ModInstruments.POWER.get().translationKey(), "%.0f kW", ease("power", i.powerKilowatts())));
        if (i.flight().shown()) {
            FlightReading f = i.flight();
            if (Double.isFinite(f.stall())) {
                flight.add(reading(Icon.WING, "vehicle.mechanica.stall", "%.0f km/h", 3.6 * f.stall()));
            }
            flight.add(reading(Icon.GROUND, "vehicle.mechanica.height", f.height() >= FAR ? "> %.0f m" : "%.0f m", Math.min(FAR, ease("height", f.height()))));
            flight.add(new Line(Icon.WING, Component.translatable("vehicle.mechanica.flaps", Math.round(100.0 * f.flaps()), VehicleInput.FLAPS.getTranslatedKeyMessage()), NORMAL, f.flaps(), LOAD));
            if (!Double.isNaN(f.gear())) {
                flight.add(new Line(Icon.TIRE, Component.translatable("vehicle.mechanica.landing_gear." + (f.gear() == 0.0 ? "down" : f.gear() == 1.0 ? "up" : "moving"), VehicleInput.LANDING_GEAR.getTranslatedKeyMessage()), NORMAL));
            }
        }
        if (!i.kind().drives()) {
            flight.add(reading(Icon.ALTITUDE, ModInstruments.ALTIMETER.get().translationKey(), "%.0f m", ease("altitude", i.altitude())));
            flight.add(reading(Icon.CLIMB, ModInstruments.VARIOMETER.get().translationKey(), "%+.1f m/s", ease("climb", i.climb())));
            flight.add(new Line(Icon.HORIZON, Component.translatable(ModInstruments.HORIZON.get().translationKey())
                    .append(String.format(Locale.ROOT, ": %+.0f° / %+.0f°", ease("pitch", i.pitchDegrees()), ease("roll", i.rollDegrees()))), NORMAL));
        }
        if (i.kind() == VehicleKind.SUBMARINE) {
            flight.add(reading(Icon.DEPTH, "vehicle.mechanica.depth", "%.1f m", ease("depth", depth)));
            flight.add(reading(Icon.CLIMB, ModInstruments.VARIOMETER.get().translationKey(), "%+.1f m/s", ease("climb", i.climb())));
            flight.add(new Line(Icon.DEPTH, Component.translatable("vehicle.mechanica.ballast").append(String.format(Locale.ROOT, ": %.0f%%", 100.0 * i.ballast())), NORMAL, i.ballast(), LOAD));
        }
        if (i.kind() == VehicleKind.CRAFT) {
            flight.add(Double.isNaN(i.course()) ? new Line(Icon.AUTOPILOT, Component.translatable("vehicle.mechanica.autopilot.off", VehicleInput.AUTOPILOT.getTranslatedKeyMessage()), NORMAL)
                    : new Line(Icon.AUTOPILOT, Component.translatable("vehicle.mechanica.autopilot.on", Math.round(i.course())), ACTIVE));
        }
        if (!Double.isNaN(i.fuel())) {
            double fuel = ease("fuel", i.fuel());
            energy.add(new Line(Icon.FUEL, Component.translatable("vehicle.mechanica.fuel").append(String.format(Locale.ROOT, ": %.0f%%", 100.0 * fuel)), fuel < LOW_FUEL ? ALERT : NORMAL, fuel, fuel < LOW_FUEL ? ALERT : FUEL));
            if (!Double.isNaN(i.fuelMinutes())) {
                energy.add(new Line(Icon.CLOCK, minutes(i.fuelMinutes()), DIM));
            }
        }
        if (!Double.isNaN(i.charge())) {
            double charge = ease("charge", i.charge());
            energy.add(new Line(Icon.BATTERY, Component.translatable("vehicle.mechanica.charge").append(String.format(Locale.ROOT, ": %.0f%%", 100.0 * charge)), charge < LOW_FUEL ? ALERT : NORMAL, charge, charge < LOW_FUEL ? ALERT : CHARGE));
            if (!Double.isNaN(i.chargeMinutes())) {
                energy.add(new Line(Icon.CLOCK, minutes(i.chargeMinutes()), DIM));
            }
        }
        if (!Double.isNaN(i.revs())) {
            double revs = ease("revs", i.revs());
            boolean red = i.revs() > RED_LINE;
            engine.add(new Line(Icon.REVS, Component.translatable("vehicle.mechanica.revs", Math.round(revs * Instruments.MAX_RPM), Math.round(Instruments.MAX_RPM)), red ? ALERT : NORMAL, revs, red ? ALERT : revs > 0.8 ? STARTING : ACTIVE));
        }
        if (!Double.isNaN(i.engineCelsius())) {
            engine.add(new Line(Icon.HEAT, Component.translatable("vehicle.mechanica.build.heat", Math.round(ease("heat", i.engineCelsius()))), i.warnings().contains(VehicleState.Warning.HOT_ENGINE) ? ALERT : NORMAL));
        }
        GearReading g = i.gears();
        if (g.gear() > 0) {
            engine.add(new Line(Icon.GEAR, Component.translatable(g.automatic() ? "vehicle.mechanica.gear.automatic" : "vehicle.mechanica.gear", g.gear(),
                    VehicleInput.GEAR_DOWN.getTranslatedKeyMessage(), VehicleInput.GEAR_UP.getTranslatedKeyMessage()), NORMAL));
        }
        if (g.released()) {
            engine.add(new Line(Icon.GEAR, Component.translatable("vehicle.mechanica.clutch.released", VehicleInput.CLUTCH.getTranslatedKeyMessage()), ALERT));
        }
        if (g.locked()) {
            engine.add(new Line(Icon.LOCK, Component.translatable("vehicle.mechanica.locked", VehicleInput.LOCK.getTranslatedKeyMessage()), ACTIVE));
        }
        if (g.parked()) {
            engine.add(new Line(Icon.PARK, Component.translatable("vehicle.mechanica.parked", VehicleInput.PARK.getTranslatedKeyMessage()), ALERT));
        }
        if (i.kind() == VehicleKind.AIRPLANE && i.strain() > SHOWN_STRAIN) {
            body.add(new Line(Icon.WING, Component.translatable("vehicle.mechanica.wing_strain", Math.round(100.0 * i.strain())), i.strain() > 1.0 ? ALERT : NORMAL, ease("strain", i.strain()), i.strain() > 1.0 ? ALERT : LOAD));
        }
        if (i.kind().drives() && i.strain() > SHOWN_STRAIN) {
            body.add(new Line(Icon.FRAME, Component.translatable("vehicle.mechanica.strain", Math.round(100.0 * i.strain())), i.strain() > 1.0 ? ALERT : NORMAL, ease("strain", i.strain()), i.strain() > 1.0 ? ALERT : LOAD));
        }
        if (i.springs() > SHOWN_STRAIN) {
            double springs = Math.min(MOST_SHOWN, i.springs());
            body.add(new Line(Icon.SPRING, Component.translatable("vehicle.mechanica.springs", Math.round(100.0 * springs)), springs > 1.0 ? ALERT : NORMAL, ease("springs", springs), springs > 1.0 ? ALERT : LOAD));
        }
        if (!Double.isNaN(i.air())) {
            body.add(new Line(Icon.AIR, Component.translatable("vehicle.mechanica.air", Math.round(100.0 * i.air()), Component.translatable("vehicle.mechanica.air." + (i.ride() < 0.0 ? "low" : i.ride() > 0.0 ? "high" : "normal")),
                    VehicleInput.RIDE.getTranslatedKeyMessage()), NORMAL));
        }
        if (i.oil().shown()) {
            boolean bad = i.warnings().contains(VehicleState.Warning.LOW_OIL) || i.warnings().contains(VehicleState.Warning.DIRTY_OIL);
            body.add(new Line(Icon.OIL, Component.translatable("vehicle.mechanica.oil.hud", Math.round(i.oil().bar()), Math.round(i.oil().liters()), Math.round(100.0 * i.oil().dirt())), bad ? ALERT : NORMAL));
        }
        if (!Double.isNaN(i.tread())) {
            body.add(new Line(Icon.TIRE, Component.translatable("vehicle.mechanica.tread", Math.round(100.0 * i.tread())), i.tread() >= Tire.WORN ? ALERT : NORMAL, i.tread(), i.tread() >= Tire.WORN ? ALERT : LOAD));
        }
        if (i.brakes() > WARM) {
            boolean hot = i.warnings().contains(VehicleState.Warning.HOT_BRAKES);
            body.add(new Line(Icon.BRAKE, Component.translatable("vehicle.mechanica.brakes", Math.round(100.0 * i.brakes())), hot ? ALERT : NORMAL, ease("brakes", i.brakes()), hot ? ALERT : STARTING));
        }
        if (!ClientConfig.HUD_SPEED.getAsBoolean()) {
            status.removeIf(l -> l.icon == Icon.SPEED);
        }
        if (!ClientConfig.HUD_HEADING.getAsBoolean()) {
            status.removeIf(l -> l.icon == Icon.HEADING);
        }
        if (!ClientConfig.HUD_THROTTLE.getAsBoolean()) {
            status.removeIf(l -> l.icon == Icon.THROTTLE || l.icon == Icon.POWER);
        }
        if (!ClientConfig.HUD_ALTITUDE.getAsBoolean()) {
            flight.removeIf(l -> l.icon == Icon.GROUND || l.icon == Icon.ALTITUDE || l.icon == Icon.CLIMB || l.icon == Icon.DEPTH);
        }
        if (!ClientConfig.HUD_ATTITUDE.getAsBoolean()) {
            flight.removeIf(l -> l.icon == Icon.HORIZON);
        }
        return List.of(status, flight, ClientConfig.HUD_FUEL.getAsBoolean() ? energy : List.of(), ClientConfig.HUD_ENGINE.getAsBoolean() ? engine : List.of(),
                ClientConfig.HUD_STRUCTURE.getAsBoolean() ? body : List.of());
    }

    private static Line reading(Icon icon, String name, String format, double value) {
        return new Line(icon, Component.translatable(name).append(": " + String.format(Locale.ROOT, format, value)), NORMAL);
    }
}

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
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/** Painel de texto para quem esta sentado num veiculo. */
final class VehicleHud {
    private static final int MARGIN = 6;
    private static final int LINE = 10;
    private static final int PAD = 3;
    private static final int GLASS = 0x10191A;
    private static final int OPAQUE = 255;
    private static final int ALPHA_SHIFT = 24;
    private static final int NORMAL = 0xFFFFFF;
    private static final int ALERT = 0xFF5555;
    private static final double LOW_FUEL = 0.1;
    /** Perto demais do estol. */
    private static final double SLOW = 1.1;
    /** Mais alto que isto o painel nao mede (m). */
    private static final double FAR = 35.0;
    private static final int ACTIVE = 0x7FE0A0;
    private static final double RED_LINE = 0.95;
    /** Folgado, o chassi nao aparece no painel. */
    private static final double SHOWN_STRAIN = 0.3;
    private static final double MOST_SHOWN = 9.99;
    /** Freios mais frios que isto nao aparecem. */
    private static final double WARM = 0.25;

    private record Line(Component text, int color) {}

    private VehicleHud() {}

    static void render(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui || mc.player == null || !(mc.player.getVehicle() instanceof StructureEntity entity)
                || entity.instruments() == null) {
            return;
        }
        List<Line> lines = lines(entity.instruments(), Math.max(0.0, entity.waterLevel() - entity.getBoundingBox().maxY), arms(entity));
        int width = lines.stream().mapToInt(line -> mc.font.width(line.text)).max().orElse(0);
        graphics.fill(MARGIN - PAD, MARGIN - PAD, MARGIN + width + PAD, MARGIN + lines.size() * LINE + PAD - 1, background());
        int y = MARGIN;
        for (Line line : lines) {
            graphics.drawString(mc.font, line.text, MARGIN, y, line.color);
            y += LINE;
        }
    }

    /** Vidro escuro, como o das telas do mod, com a opacidade escolhida pelo jogador. */
    private static int background() {
        return (int) Math.round(OPAQUE * ClientConfig.HUD_OPACITY.getAsDouble()) << ALPHA_SHIFT | GLASS;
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
    private static List<Line> arms(StructureEntity entity) {
        Limbs limbs = entity.replica() == null ? null : entity.replica().limbs();
        if (limbs == null) {
            return List.of();
        }
        List<Line> out = new ArrayList<>();
        for (int j = 0; j < limbs.joints().size(); j++) {
            Joint k = limbs.joints().get(j);
            long degrees = k.kind().slides() ? Math.round(100.0 * limbs.angle(j)) : Math.round(Math.toDegrees(Math.IEEEremainder(limbs.angle(j), 2.0 * Math.PI)));
            out.add(new Line(k.kind().steered() ? Component.translatable("vehicle.mechanica.joint.bend", degrees)
                    : Component.translatable("vehicle.mechanica.joint.hud." + k.kind().name().toLowerCase(Locale.ROOT), degrees, shortName(VehicleInput.ARMS.get(2 * k.channel())), shortName(VehicleInput.ARMS.get(2 * k.channel() + 1))), NORMAL));
        }
        return out;
    }

    private static List<Line> lines(Instruments i, double depth, List<Line> arms) {
        List<Line> out = new ArrayList<>();
        out.add(new Line(Component.translatable("vehicle.mechanica.kind." + i.kind().name().toLowerCase(Locale.ROOT)).append(": ")
                .append(Component.translatable(i.state().translationKey())), NORMAL));
        boolean slow = i.flight().shown() && i.flight().height() > 1.0 && i.airspeed() < SLOW * i.flight().stall();
        out.add(new Line(reading(ModInstruments.AIRSPEED.get().translationKey(), "%.0f km/h", 3.6 * i.airspeed()).text(), slow ? ALERT : NORMAL));
        if (i.flight().shown()) {
            FlightReading f = i.flight();
            if (Double.isFinite(f.stall())) {
                out.add(reading("vehicle.mechanica.stall", "%.0f km/h", 3.6 * f.stall()));
            }
            out.add(reading("vehicle.mechanica.height", f.height() >= FAR ? "> %.0f m" : "%.0f m", Math.min(FAR, f.height())));
            out.add(new Line(Component.translatable("vehicle.mechanica.flaps", Math.round(100.0 * f.flaps()), VehicleInput.FLAPS.getTranslatedKeyMessage()), NORMAL));
            if (!Double.isNaN(f.gear())) {
                out.add(new Line(Component.translatable("vehicle.mechanica.landing_gear." + (f.gear() == 0.0 ? "down" : f.gear() == 1.0 ? "up" : "moving"), VehicleInput.LANDING_GEAR.getTranslatedKeyMessage()), NORMAL));
            }
        }
        out.add(reading(ModInstruments.COMPASS.get().translationKey(), "%.0f°", i.headingDegrees()));
        if (!i.kind().drives()) {
            out.add(reading(ModInstruments.ALTIMETER.get().translationKey(), "%.0f m", i.altitude()));
            out.add(reading(ModInstruments.VARIOMETER.get().translationKey(), "%+.1f m/s", i.climb()));
            out.add(new Line(Component.translatable(ModInstruments.HORIZON.get().translationKey())
                    .append(String.format(Locale.ROOT, ": %+.0f° / %+.0f°", i.pitchDegrees(), i.rollDegrees())), NORMAL));
        }
        if (i.kind() == VehicleKind.SUBMARINE) {
            out.add(reading("vehicle.mechanica.depth", "%.1f m", depth));
            out.add(reading(ModInstruments.VARIOMETER.get().translationKey(), "%+.1f m/s", i.climb()));
            out.add(reading("vehicle.mechanica.ballast", "%.0f%%", 100.0 * i.ballast()));
        }
        if (i.kind() == VehicleKind.CRAFT) {
            out.add(Double.isNaN(i.course()) ? new Line(Component.translatable("vehicle.mechanica.autopilot.off", VehicleInput.AUTOPILOT.getTranslatedKeyMessage()), NORMAL)
                    : new Line(Component.translatable("vehicle.mechanica.autopilot.on", Math.round(i.course())), ACTIVE));
        }
        out.add(reading(ModInstruments.THROTTLE.get().translationKey(), "%.0f%%", 100.0 * i.throttle()));
        out.add(reading(ModInstruments.POWER.get().translationKey(), "%.0f kW", i.powerKilowatts()));
        if (!Double.isNaN(i.fuel())) {
            String left = Double.isNaN(i.fuelMinutes()) ? "" : String.format(Locale.ROOT, i.fuelMinutes() < 10.0 ? " (~%.1f min)" : " (~%.0f min)", i.fuelMinutes());
            out.add(new Line(Component.translatable("vehicle.mechanica.fuel").append(String.format(Locale.ROOT, ": %.0f%%", 100.0 * i.fuel()) + left), i.fuel() < LOW_FUEL ? ALERT : NORMAL));
        }
        if (!Double.isNaN(i.charge())) {
            String left = Double.isNaN(i.chargeMinutes()) ? "" : String.format(Locale.ROOT, i.chargeMinutes() < 10.0 ? " (~%.1f min)" : " (~%.0f min)", i.chargeMinutes());
            out.add(new Line(Component.translatable("vehicle.mechanica.charge").append(String.format(Locale.ROOT, ": %.0f%%", 100.0 * i.charge()) + left), i.charge() < LOW_FUEL ? ALERT : NORMAL));
        }
        if (!Double.isNaN(i.engineCelsius())) {
            out.add(new Line(Component.translatable("vehicle.mechanica.build.heat", Math.round(i.engineCelsius())), i.warnings().contains(VehicleState.Warning.HOT_ENGINE) ? ALERT : NORMAL));
        }
        if (!Double.isNaN(i.revs())) {
            out.add(new Line(Component.translatable("vehicle.mechanica.revs", Math.round(i.revs() * Instruments.MAX_RPM), Math.round(Instruments.MAX_RPM)), i.revs() > RED_LINE ? ALERT : NORMAL));
        }
        if (i.kind().drives() && i.strain() > SHOWN_STRAIN) {
            out.add(new Line(Component.translatable("vehicle.mechanica.strain", Math.round(100.0 * i.strain())), i.strain() > 1.0 ? ALERT : NORMAL));
        }
        if (i.springs() > SHOWN_STRAIN) {
            out.add(new Line(Component.translatable("vehicle.mechanica.springs", Math.round(100.0 * Math.min(MOST_SHOWN, i.springs()))), i.springs() > 1.0 ? ALERT : NORMAL));
        }
        if (!Double.isNaN(i.air())) {
            out.add(new Line(Component.translatable("vehicle.mechanica.air", Math.round(100.0 * i.air()), Component.translatable("vehicle.mechanica.air." + (i.ride() < 0.0 ? "low" : i.ride() > 0.0 ? "high" : "normal")),
                    VehicleInput.RIDE.getTranslatedKeyMessage()), NORMAL));
        }
        if (i.oil().shown()) {
            boolean bad = i.warnings().contains(VehicleState.Warning.LOW_OIL) || i.warnings().contains(VehicleState.Warning.DIRTY_OIL);
            out.add(new Line(Component.translatable("vehicle.mechanica.oil.hud", Math.round(i.oil().bar()), Math.round(i.oil().liters()), Math.round(100.0 * i.oil().dirt())), bad ? ALERT : NORMAL));
        }
        if (!Double.isNaN(i.tread())) {
            out.add(new Line(Component.translatable("vehicle.mechanica.tread", Math.round(100.0 * i.tread())), i.tread() >= Tire.WORN ? ALERT : NORMAL));
        }
        GearReading g = i.gears();
        if (g.gear() > 0) {
            out.add(new Line(Component.translatable(g.automatic() ? "vehicle.mechanica.gear.automatic" : "vehicle.mechanica.gear", g.gear(),
                    VehicleInput.GEAR_DOWN.getTranslatedKeyMessage(), VehicleInput.GEAR_UP.getTranslatedKeyMessage()), NORMAL));
        }
        if (g.released()) {
            out.add(new Line(Component.translatable("vehicle.mechanica.clutch.released", VehicleInput.CLUTCH.getTranslatedKeyMessage()), ALERT));
        }
        if (g.locked()) {
            out.add(new Line(Component.translatable("vehicle.mechanica.locked", VehicleInput.LOCK.getTranslatedKeyMessage()), ACTIVE));
        }
        if (g.parked()) {
            out.add(new Line(Component.translatable("vehicle.mechanica.parked", VehicleInput.PARK.getTranslatedKeyMessage()), ALERT));
        }
        if (i.brakes() > WARM) {
            out.add(new Line(Component.translatable("vehicle.mechanica.brakes", Math.round(100.0 * i.brakes())), i.warnings().contains(VehicleState.Warning.HOT_BRAKES) ? ALERT : NORMAL));
        }
        out.addAll(arms);
        for (VehicleState.Warning w : VehicleState.Warning.values()) {
            if (i.warnings().contains(w)) {
                out.add(new Line(Component.translatable("vehicle.mechanica.warning." + w.name().toLowerCase(Locale.ROOT), VehicleInput.ENGINE.getTranslatedKeyMessage()), ALERT));
            }
        }
        return out;
    }

    private static Line reading(String name, String format, double value) {
        return new Line(Component.translatable(name).append(": " + String.format(Locale.ROOT, format, value)), NORMAL);
    }
}

package com.mechanica.client.structure;

import com.mechanica.client.ClientConfig;
import com.mechanica.registry.ModInstruments;
import com.mechanica.structures.entity.StructureEntity;
import com.mechanica.structures.vehicle.GearReading;
import com.mechanica.structures.vehicle.Instruments;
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
    private static final double RED_LINE = 0.95;

    private record Line(Component text, int color) {}

    private VehicleHud() {}

    static void render(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui || mc.player == null || !(mc.player.getVehicle() instanceof StructureEntity entity)
                || entity.instruments() == null) {
            return;
        }
        List<Line> lines = lines(entity.instruments(), Math.max(0.0, entity.waterLevel() - entity.getBoundingBox().maxY));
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

    private static List<Line> lines(Instruments i, double depth) {
        List<Line> out = new ArrayList<>();
        out.add(new Line(Component.translatable("vehicle.mechanica.kind." + i.kind().name().toLowerCase(Locale.ROOT)).append(": ")
                .append(Component.translatable(i.state().translationKey())), NORMAL));
        out.add(reading(ModInstruments.AIRSPEED.get().translationKey(), "%.0f km/h", 3.6 * i.airspeed()));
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
        GearReading g = i.gears();
        if (g.gear() > 0) {
            out.add(new Line(Component.translatable(g.automatic() ? "vehicle.mechanica.gear.automatic" : "vehicle.mechanica.gear", g.gear(),
                    VehicleInput.GEAR_DOWN.getTranslatedKeyMessage(), VehicleInput.GEAR_UP.getTranslatedKeyMessage()), NORMAL));
        }
        if (g.released()) {
            out.add(new Line(Component.translatable("vehicle.mechanica.clutch.released", VehicleInput.CLUTCH.getTranslatedKeyMessage()), ALERT));
        }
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

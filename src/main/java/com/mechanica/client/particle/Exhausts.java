package com.mechanica.client.particle;

import com.mechanica.structures.vehicle.EngineSize;
import java.util.List;
import net.minecraft.world.phys.Vec3;

/** De onde sai a fumaca de cada motor de veiculo, conforme os modelos de {@code tools/art}. */
final class Exhausts {
    private static final double PIXEL = 1.0 / 16.0;

    private Exhausts() {}

    /** Pontos no bloco virado para o norte (blocos). */
    static List<Vec3> of(EngineSize size) {
        return switch (size) {
            case ELECTRIC_COPPER, ELECTRIC_MAGNET, LARGE_ELECTRIC_COPPER, LARGE_ELECTRIC_MAGNET -> List.of();
            case COMPACT -> List.of(pixels(13.2, 13.8, 8.0));
            case ASSEMBLED -> List.of(pixels(11.8, 16.0, 13.6));
            case V_BLOCK -> List.of(pixels(4.0, 15.6, 14.4), pixels(12.0, 15.6, 14.4));
            case INDUSTRIAL -> List.of(pixels(3.6, 16.0, 14.6), pixels(12.4, 16.0, 14.6));
            case STANDARD -> List.of(pixels(1.6, 6.6, 15.4), pixels(14.4, 6.6, 15.4));
            case THRUSTER, LARGE_THRUSTER, REACTOR -> List.of(); // ver VehicleTrail.plasma
            case JET -> List.of(pixels(8.0, 8.0, 18.0));
            case TURBOFAN -> List.of(pixels(8.0, 8.0, 34.0));
            case HEAVY, MARINE -> List.of(pixels(8.0, 16.0, 4.2), pixels(8.0, 16.0, 11.8));
        };
    }

    private static Vec3 pixels(double x, double y, double z) {
        return new Vec3(x * PIXEL, y * PIXEL, z * PIXEL);
    }
}

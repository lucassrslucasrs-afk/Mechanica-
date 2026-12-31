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
        if (size.builtFamily() != null) { // montados bloco a bloco: a fumaca sai do controlador, onde o motor e lido
            return size.builtFamily() == EngineSize.Built.COMBUSTION || size.builtFamily() == EngineSize.Built.STEAM ? List.of(pixels(8.0, 16.0, 8.0)) : List.of();
        }
        if (size.motor() != null || size.thrust() > 0.0 && size.tank() == 0 || size == EngineSize.REACTOR) {
            return List.of(); // eletricos; plasma em VehicleTrail.plasma
        }
        if (size == EngineSize.COMPACT) {
            return List.of(pixels(13.2, 13.8, 8.0));
        }
        if (size == EngineSize.ASSEMBLED) {
            return List.of(pixels(11.8, 16.0, 13.6));
        }
        if (size == EngineSize.V_BLOCK) {
            return List.of(pixels(4.0, 15.6, 14.4), pixels(12.0, 15.6, 14.4));
        }
        if (size == EngineSize.INDUSTRIAL) {
            return List.of(pixels(3.6, 16.0, 14.6), pixels(12.4, 16.0, 14.6));
        }
        if (size == EngineSize.STANDARD) {
            return List.of(pixels(1.6, 6.6, 15.4), pixels(14.4, 6.6, 15.4));
        }
        if (size == EngineSize.JET) {
            return List.of(pixels(8.0, 8.0, 18.0));
        }
        if (size == EngineSize.TURBOFAN) {
            return List.of(pixels(8.0, 8.0, 34.0));
        }
        return List.of(pixels(8.0, 16.0, 4.2), pixels(8.0, 16.0, 11.8));
    }

    private static Vec3 pixels(double x, double y, double z) {
        return new Vec3(x * PIXEL, y * PIXEL, z * PIXEL);
    }
}

package com.mechanica.structures.minecraft;

import com.mechanica.api.network.Face;
import com.mechanica.structures.vehicle.EngineSize;
import net.minecraft.nbt.CompoundTag;

/**
 * Controlador de motor montado bloco a bloco que tambem funciona num veiculo. O motor no chao grava, nos proprios dados, as
 * medidas que calculou pelas pecas (potencia, peso, rendimento, calor) e o lado por onde sai o eixo; o veiculo le dali, sem
 * precisar do mundo em volta.
 */
public interface BuiltVehicleEngine {
    String WATTS = "vehicle_watts";
    String MASS = "vehicle_mass";
    String EFFICIENCY = "vehicle_efficiency";
    String COOLING = "vehicle_cooling";
    String FAMILY = "vehicle_family";
    String OUT = "vehicle_out";

    /** Peso so do controlador; as pecas pesam por si (kg). */
    double CONTROLLER_KG = 80.0;

    /** Grava o motor pronto; com {@code size} nulo, apaga (motor incompleto ou que nao anda num veiculo). */
    static void write(CompoundTag tag, EngineSize size, Face out) {
        if (size == null || out == null || size.builtFamily() == null) {
            tag.remove(FAMILY);
            return;
        }
        tag.putString(FAMILY, size.builtFamily().name());
        tag.putDouble(WATTS, size.watts());
        tag.putDouble(MASS, size.massKg());
        tag.putDouble(EFFICIENCY, size.efficiency());
        tag.putDouble(COOLING, size.airCoolingWatts());
        tag.putInt(OUT, out.ordinal());
    }

    /** O motor gravado; nulo se nao ha. */
    static EngineSize read(CompoundTag data) {
        if (data == null || !data.contains(FAMILY)) {
            return null;
        }
        EngineSize.Built family;
        try {
            family = EngineSize.Built.valueOf(data.getString(FAMILY));
        } catch (IllegalArgumentException e) {
            return null;
        }
        double watts = data.getDouble(WATTS);
        double eff = data.getDouble(EFFICIENCY);
        if (!(watts > 0.0) || !Double.isFinite(watts) || !(eff > 0.0) || eff > 1.0) {
            return null;
        }
        return EngineSize.built(family, watts, data.getDouble(MASS), eff, data.getDouble(COOLING));
    }

    /** Lado por onde sai o eixo; nulo se nao ha motor gravado. */
    static Face out(CompoundTag data) {
        if (read(data) == null) {
            return null;
        }
        int i = data.getInt(OUT);
        return i >= 0 && i < Face.values().length ? Face.values()[i] : null;
    }
}

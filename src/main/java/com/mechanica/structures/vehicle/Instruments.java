package com.mechanica.structures.vehicle;

import java.util.EnumSet;
import java.util.Set;

/**
 * Leitura do painel.
 *
 * @param airspeed m/s em relacao ao ar
 * @param altitude m acima do nivel do mar
 * @param climb m/s
 * @param headingDegrees 0 = norte, 90 = leste
 * @param pitchDegrees positivo = nariz para cima
 * @param rollDegrees positivo = asa direita abaixada
 * @param throttle -1 a 1
 * @param powerKilowatts potencia em uso
 * @param fuel de 0 a 1; NaN se o veiculo nao tem tanque
 * @param fuelMinutes quanto o tanque dura neste ritmo; NaN com o motor desligado
 * @param engineCelsius temperatura do motor mais quente; NaN se nenhum esquenta
 * @param revs giro do motor de um carro, de 0 a 1 do maximo; NaN nos outros
 * @param gears marcha e embreagem
 */
public record Instruments(VehicleKind kind, VehicleState state, Set<VehicleState.Warning> warnings, double airspeed, double altitude,
                          double climb, double headingDegrees, double pitchDegrees, double rollDegrees, double throttle,
                          double powerKilowatts, double fuel, double fuelMinutes, double engineCelsius, double revs, GearReading gears) {
    /** Giro no maximo (RPM). */
    public static final double MAX_RPM = DriveBuilder.MAX_OMEGA * 30.0 / Math.PI;
    /** Quantidade de numeros de {@link #values}. */
    public static final int VALUES = 12;
    private static final int GEAR_SHIFT = 24;

    public Instruments {
        warnings = Set.copyOf(warnings);
    }

    /** Acrescenta o que so quem guarda o carvao e os motores sabe. */
    public Instruments withEngine(double fraction, double minutes, double celsius, Set<VehicleState.Warning> more) {
        EnumSet<VehicleState.Warning> all = EnumSet.noneOf(VehicleState.Warning.class);
        all.addAll(warnings);
        all.addAll(more);
        return new Instruments(kind, state, all, airspeed, altitude, climb, headingDegrees, pitchDegrees, rollDegrees, throttle, powerKilowatts, fraction, minutes, celsius, revs, gears);
    }

    // ---------- rede ----------

    public float[] values() {
        return new float[] {(float) airspeed, (float) altitude, (float) climb, (float) headingDegrees, (float) pitchDegrees,
                (float) rollDegrees, (float) throttle, (float) powerKilowatts, (float) fuel, (float) fuelMinutes, (float) engineCelsius, (float) revs};
    }

    /** Tipo, estado, avisos e marcha num inteiro. */
    public int flags() {
        int bits = kind.ordinal() | state.ordinal() << 4 | gears.bits() << GEAR_SHIFT;
        for (VehicleState.Warning w : warnings) {
            bits |= 1 << 8 + w.ordinal();
        }
        return bits;
    }

    /** Desfaz {@link #values} e {@link #flags}; recusa valores que nao existem. */
    public static Instruments read(int flags, float[] v) {
        int kind = flags & 15;
        int state = flags >> 4 & 15;
        if (v.length != VALUES || kind >= VehicleKind.values().length || state >= VehicleState.values().length) {
            throw new IllegalArgumentException("Painel invalido");
        }
        EnumSet<VehicleState.Warning> warnings = EnumSet.noneOf(VehicleState.Warning.class);
        for (VehicleState.Warning w : VehicleState.Warning.values()) {
            if ((flags >> 8 + w.ordinal() & 1) != 0) {
                warnings.add(w);
            }
        }
        return new Instruments(VehicleKind.values()[kind], VehicleState.values()[state], warnings, v[0], v[1], v[2], v[3], v[4], v[5], v[6], v[7], v[8], v[9], v[10], v[11],
                GearReading.of(flags >> GEAR_SHIFT));
    }
}

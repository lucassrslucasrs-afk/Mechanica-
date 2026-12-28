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
 * @param charge das baterias ligadas aos motores, de 0 a 1; NaN sem motor eletrico
 * @param chargeMinutes quanto a carga dura neste ritmo; NaN desligado ou recuperando
 * @param revs giro do motor de um carro, de 0 a 1 do maximo; NaN nos outros
 * @param ballast agua nos tanques de lastro, de 0 a 1; NaN sem eles
 * @param course distancia ate o destino do piloto automatico (m); NaN sem ele
 * @param flight o que so um aviao mostra
 * @param gears marcha e embreagem
 * @param strain peso no chassi em relacao ao que ele aguenta; NaN sem rodas
 * @param tread desgaste do pior pneu, de 0 a 1; NaN se nenhum se gasta
 * @param springs peso na mola mais apertada, em relacao ao que ela aguenta; NaN sem suspensao por pecas
 * @param air pressao da suspensao a ar ou a oleo, de 0 a 1; NaN sem uma
 * @param ride altura escolhida, de -1 a 1
 * @param brakes calor do pior freio, de 0 a 1 do que ele aguenta; NaN sem rodas que freiam
 * @param oil circuito hidraulico
 */
public record Instruments(VehicleKind kind, VehicleState state, Set<VehicleState.Warning> warnings, double airspeed, double altitude,
                          double climb, double headingDegrees, double pitchDegrees, double rollDegrees, double throttle,
                          double powerKilowatts, double fuel, double fuelMinutes, double engineCelsius, double charge, double chargeMinutes, double revs, double ballast, double course, FlightReading flight, GearReading gears, double strain, double tread, double springs, double air, double ride, double brakes, OilReading oil) {
    /** Giro no maximo (RPM). */
    public static final double MAX_RPM = DriveBuilder.MAX_OMEGA * 30.0 / Math.PI;
    /** Quantidade de numeros de {@link #values}. */
    public static final int VALUES = 29;
    private static final int STATE_SHIFT = 4;
    private static final int WARNING_SHIFT = 14;
    private static final int GEAR_SHIFT = 6;

    public Instruments {
        warnings = Set.copyOf(warnings);
    }

    /** Acrescenta o que so quem guarda o carvao e os motores sabe. */
    public Instruments withEngine(double fraction, double minutes, double celsius, double charged, double chargedMinutes, Set<VehicleState.Warning> more) {
        EnumSet<VehicleState.Warning> all = EnumSet.noneOf(VehicleState.Warning.class);
        all.addAll(warnings);
        all.addAll(more);
        if (all.contains(VehicleState.Warning.NO_FUEL) && Double.isNaN(fraction) && !Double.isNaN(charged)) { // so eletrico
            all.remove(VehicleState.Warning.NO_FUEL);
            all.add(VehicleState.Warning.NO_CHARGE);
        }
        return new Instruments(kind, state, all, airspeed, altitude, climb, headingDegrees, pitchDegrees, rollDegrees, throttle, powerKilowatts, fraction, minutes, celsius, charged, chargedMinutes, revs, ballast, course, flight, gears, strain, tread, springs, air, ride, brakes, oil);
    }

    // ---------- rede ----------

    public float[] values() {
        return new float[] {(float) airspeed, (float) altitude, (float) climb, (float) headingDegrees, (float) pitchDegrees,
                (float) rollDegrees, (float) throttle, (float) powerKilowatts, (float) fuel, (float) fuelMinutes, (float) engineCelsius, (float) charge, (float) chargeMinutes, (float) revs, (float) ballast,
                (float) flight.stall(), (float) flight.height(), (float) flight.flaps(), (float) flight.gear(), (float) course, (float) strain, (float) tread, (float) springs, (float) air, (float) ride, (float) brakes, (float) oil.bar(), (float) oil.liters(), (float) oil.dirt()};
    }

    /** Tipo, estado, avisos e marcha num numero so. */
    public long flags() {
        long bits = kind.ordinal() | state.ordinal() << STATE_SHIFT | gears.bits() << GEAR_SHIFT;
        for (VehicleState.Warning w : warnings) {
            bits |= 1L << WARNING_SHIFT + w.ordinal();
        }
        return bits;
    }

    /** Desfaz {@link #values} e {@link #flags}; recusa valores que nao existem. */
    public static Instruments read(long flags, float[] v) {
        int kind = (int) flags & 15;
        int state = (int) flags >> STATE_SHIFT & 3;
        if (v.length != VALUES || kind >= VehicleKind.values().length || state >= VehicleState.values().length) {
            throw new IllegalArgumentException("Painel invalido");
        }
        EnumSet<VehicleState.Warning> warnings = EnumSet.noneOf(VehicleState.Warning.class);
        for (VehicleState.Warning w : VehicleState.Warning.values()) {
            if ((flags >> WARNING_SHIFT + w.ordinal() & 1) != 0) {
                warnings.add(w);
            }
        }
        return new Instruments(VehicleKind.values()[kind], VehicleState.values()[state], warnings, v[0], v[1], v[2], v[3], v[4], v[5], v[6], v[7], v[8], v[9], v[10], v[11], v[12], v[13], v[14], v[19],
                new FlightReading(v[15], v[16], v[17], v[18]), GearReading.of((int) flags >> GEAR_SHIFT), v[20], v[21], v[22], v[23], v[24], v[25], new OilReading(v[26], v[27], v[28]));
    }
}

package com.mechanica.industrial.metallurgy;

import java.util.function.Function;

/** Molde: recebe metal liquido ate encher e solta a peca quando ela esta solida e fria. */
public final class CastingMold {
    /** Perda de calor ao ar e com agua encostada (W/K). */
    public static final double AIR_COOLING = 40.0;
    public static final double WATER_COOLING = 160.0;
    /** Temperatura em que a peca pode ser retirada. */
    public static final double RELEASE_KELVIN = 600.0;
    /** Vazao de vazamento (kg/s). */
    private static final double POUR_RATE = 1.0;
    private static final double VESSEL_CAPACITY = 200.0;
    private static final double FULL_TOLERANCE = 1.0e-6;

    private final MetalCharge charge;
    private String metal;
    private double needed;

    public CastingMold(double kelvin, Function<String, MeltProperties> materials) {
        charge = new MetalCharge(VESSEL_CAPACITY, kelvin, materials);
    }

    public MetalCharge charge() {
        return charge;
    }

    /** Metal que esta no molde, ou nulo. */
    public String metal() {
        return metal;
    }

    public double neededKilograms() {
        return needed;
    }

    public boolean empty() {
        return metal == null;
    }

    public boolean full() {
        return metal != null && charge.totalKilograms() >= needed * (1.0 - FULL_TOLERANCE);
    }

    /** Escolhe a peca; so com o molde vazio. */
    public void begin(String metalId, double kilograms) {
        if (metal != null || !(kilograms > 0.0) || !Double.isFinite(kilograms)) {
            throw new IllegalStateException("Molde ocupado ou peca invalida");
        }
        metal = metalId;
        needed = kilograms;
    }

    /** Recoloca o estado salvo. */
    public void restore(String metalId, double kilograms, MetalCharge.Portion saved) {
        begin(metalId, kilograms);
        charge.restore(metalId, saved);
    }

    /** Recebe metal da fundicao; retorna quanto passou (kg). */
    public double pourFrom(MetalCharge source, double seconds) {
        if (metal == null || full()) {
            return 0.0;
        }
        double at = source.kelvin();
        double got = source.pourOut(metal, Math.min(POUR_RATE * seconds, needed - charge.totalKilograms()));
        if (got > 0.0) {
            charge.pourIn(metal, got, at);
        }
        return got;
    }

    public void cool(double ambientKelvin, boolean water, double seconds) {
        double c = charge.capacity();
        double rate = water ? WATER_COOLING : AIR_COOLING;
        charge.heat(-c * (charge.kelvin() - ambientKelvin) * -Math.expm1(-rate * seconds / c));
    }

    /** Solida, inteira e fria o bastante para sair. */
    public boolean ready() {
        return full() && charge.meltedKilograms(metal) == 0.0 && charge.kelvin() <= RELEASE_KELVIN;
    }

    /** Tira a peca pronta. */
    public void release() {
        if (!ready()) {
            throw new IllegalStateException("Peca ainda nao esta pronta");
        }
        clear();
    }

    /** Descarta o que houver. */
    public void clear() {
        charge.empty();
        metal = null;
        needed = 0.0;
    }
}

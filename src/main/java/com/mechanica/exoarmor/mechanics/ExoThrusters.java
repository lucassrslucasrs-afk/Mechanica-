package com.mechanica.exoarmor.mechanics;

/**
 * Propulsores: ventoinhas eletricas de alta rotacao alimentadas por um banco de supercapacitores no peitoral. A bateria da
 * armadura nao entrega quilowatts de uma vez (a basica, 1,5 kW); o capacitor junta energia devagar e solta tudo num impulso,
 * como num lancador eletromagnetico.
 *
 * <p>Toda a energia sai da fisica do movimento: salto, m·g·h; impulso, ½·m·Δv²; planar, m·g·v. Dividida pelo rendimento (30%):
 * o resto vira calor no corpo dos propulsores. Quente demais, eles travam ate esfriar.
 */
public final class ExoThrusters {
    private ExoThrusters() {}

    /** Capacitor por propulsor (J). */
    public static final double CAPACITOR_PER_UNIT = 15_000.0;
    /** Recarga do capacitor (W) e rendimento do carregador. */
    public static final double CHARGE_WATTS = 1_000.0;
    public static final double CHARGE_EFFICIENCY = 0.95;
    public static final double EFFICIENCY = 0.30;
    /** Massa termica dos propulsores (J/K) e troca com o ar (W/K). */
    public static final double HEAT_CAPACITY = 300.0;
    public static final double COOLING = 4.0;
    /** Trava a 150 C e so destrava abaixo de 80 C; avisa a 120 C. */
    public static final double LOCK_KELVIN = 423.15;
    public static final double WARN_KELVIN = 393.15;
    public static final double UNLOCK_KELVIN = 353.15;
    /** Velocidade de descida que o planar segura (m/s) e a que ele tira da queda. */
    public static final double HOVER_SINK = 2.0;
    public static final double HOVER_LIFT = 1.0;
    /** Impulso horizontal por propulsor (m/s). */
    public static final double DASH_PER_UNIT = 5.0;
    public static final double G = 9.81;

    /**
     * @param capacitor energia no capacitor (J)
     * @param kelvin temperatura dos propulsores
     * @param seconds tempo de uso somado (s)
     * @param locked travado por calor
     */
    public record State(double capacitor, double kelvin, double seconds, boolean locked) {
        public static final State COLD = new State(0.0, 298.15, 0.0, false);
    }

    public static double capacity(double thrust) {
        return CAPACITOR_PER_UNIT * thrust;
    }

    /** Energia de um salto mais alto: m·g·Δh / rendimento. */
    public static double jumpCost(double kg, double extraHeight) {
        return kg * G * Math.max(0.0, extraHeight) / EFFICIENCY;
    }

    /** Energia de um impulso: ½·m·Δv² / rendimento. */
    public static double dashCost(double kg, double deltaV) {
        return 0.5 * kg * deltaV * deltaV / EFFICIENCY;
    }

    /** Energia de planar por um tempo: segura m·g·v da queda. */
    public static double hoverCost(double kg, double seconds) {
        return kg * G * HOVER_LIFT * seconds / EFFICIENCY;
    }

    public static boolean canFire(State s, double cost) {
        return !s.locked() && s.capacitor() >= cost;
    }

    /** Gasta do capacitor; as perdas esquentam os propulsores. */
    public static State fire(State s, double cost, double seconds) {
        double used = Math.min(cost, s.capacitor());
        double kelvin = s.kelvin() + used * (1.0 - EFFICIENCY) / HEAT_CAPACITY;
        return new State(s.capacitor() - used, kelvin, s.seconds() + seconds, s.locked() || kelvin >= LOCK_KELVIN);
    }

    /** Quanto o capacitor quer da bateria agora (W). */
    public static double wants(State s, double thrust, double dt) {
        return Math.max(0.0, Math.min(CHARGE_WATTS, (capacity(thrust) - s.capacitor()) / CHARGE_EFFICIENCY / dt));
    }

    /**
     * Um passo: esfria (mais com refrigerador), recebe a recarga e destrava quando esfriou.
     *
     * @param chargedJoules energia que a bateria mandou
     * @param extraCooling refrigeradores (W/K)
     */
    public static State step(State s, double thrust, double chargedJoules, double ambientKelvin, double extraCooling, double dt) {
        double kelvin = s.kelvin() - (COOLING + extraCooling) * (s.kelvin() - ambientKelvin) * dt / HEAT_CAPACITY;
        double cap = Math.min(capacity(thrust), s.capacitor() + Math.max(0.0, chargedJoules) * CHARGE_EFFICIENCY);
        return new State(cap, kelvin, s.seconds(), s.locked() && kelvin > UNLOCK_KELVIN);
    }
}

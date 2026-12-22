package com.mechanica.thermal.steam;

import com.mechanica.fluid.FluidNetwork;
import com.mechanica.physics.Constants;
import com.mechanica.thermal.transfer.HeatTransferMath;
import com.mechanica.thermal.transfer.ThermalNetwork;

/**
 * Vaso fechado com agua e vapor em equilibrio. Serve de caldeira (recebe calor, fornece vapor) e de condensador
 * (recebe vapor, perde calor). So guarda massa e energia; temperatura e pressao saem delas, entao ferver, condensar e
 * superaquecer nao precisam de regras proprias.
 *
 * <p>Nao ha ar dentro: frio, o vaso fica em vacuo. Nao e thread-safe: usar so na thread de simulacao do servidor.
 */
public final class SteamVessel {
    /** Fracao da pressao de alivio em que a valvula volta a fechar. */
    public static final double RELIEF_CLOSE_FRACTION = 0.93;
    /** Fracao da troca de calor que resta quando a parede so toca vapor. */
    public static final double DRY_CONTACT = 0.03;
    static final double MAX_STEP_SECONDS = 0.05;
    /** Maior fracao do vapor retirada de uma vez, para a pressao acompanhar. */
    private static final double MAX_VAPOR_DRAW = 0.25;
    private static final double MAX_KELVIN = 5000.0;
    private static final int MAX_ITERATIONS = 200;
    private static final double TOLERANCE = 1.0e-13;

    private final VesselSpec spec;
    private double mass;
    private double energy;
    private boolean reliefOpen;
    private boolean ruptured;
    private double kelvin;
    private double liquid;
    private double ventedKg;
    private double ventedJoules;

    public SteamVessel(VesselSpec spec, VesselState state) {
        if (spec == null || state == null) {
            throw new IllegalArgumentException("spec e state obrigatorios");
        }
        this.spec = spec;
        this.mass = state.massKg();
        this.energy = state.energyJoules();
        this.reliefOpen = state.reliefOpen();
        this.ruptured = state.ruptured();
        this.kelvin = SteamMath.MIN_KELVIN;
        settle();
    }

    /** Vaso com agua a uma temperatura; o espaco livre ja contem o vapor de equilibrio. */
    public static SteamVessel filled(VesselSpec spec, double massKg, double kelvin) {
        SteamVessel v = new SteamVessel(spec, VesselState.EMPTY);
        SteamMath.requirePositive(massKg, "massKg");
        if (!(kelvin >= SteamMath.MIN_KELVIN && kelvin < SteamMath.CRITICAL_KELVIN)) {
            throw new IllegalArgumentException("Temperatura fora da faixa da agua: " + kelvin);
        }
        if (massKg > spec.maxLiquidFraction() * spec.volumeM3() * SteamMath.LIQUID_DENSITY) {
            throw new IllegalArgumentException("Agua demais para o vaso: " + massKg + " kg");
        }
        v.mass = massKg;
        v.energy = v.energyAt(kelvin);
        v.settle();
        return v;
    }

    public VesselSpec spec() {
        return spec;
    }

    public VesselState state() {
        return new VesselState(mass, energy, reliefOpen, ruptured);
    }

    // ---------- equilibrio ----------

    /** Massa de liquido se o conteudo estivesse a {@code t}. */
    private double liquidAt(double t) {
        double saturated = Math.min(t, SteamMath.CRITICAL_KELVIN);
        double density = SteamMath.vaporDensity(SteamMath.saturationPressure(saturated), saturated);
        return Math.max(0.0, (mass - spec.volumeM3() * density) / (1.0 - density / SteamMath.LIQUID_DENSITY));
    }

    private double energyAt(double t) {
        double l = liquidAt(t);
        return l * SteamMath.liquidEnergy(t) + (mass - l) * SteamMath.vaporEnergy(t);
    }

    /** Encontra a temperatura em que a energia interna do conteudo e a armazenada (funcao crescente). */
    private void settle() {
        if (mass == 0.0) {
            energy = 0.0;
            liquid = 0.0;
            kelvin = SteamMath.MIN_KELVIN;
            return;
        }
        double low = SteamMath.MIN_KELVIN;
        double high = MAX_KELVIN;
        double t = kelvin;
        for (int i = 0; i < MAX_ITERATIONS; i++) {
            double excess = energyAt(t) - energy;
            if (excess > 0.0) {
                high = t;
            } else {
                low = t;
            }
            double next = t - excess / slopeAt(t);
            if (!(next > low && next < high)) {
                next = 0.5 * (low + high);
            }
            boolean done = Math.abs(next - t) <= TOLERANCE * t;
            t = next;
            if (done) {
                break;
            }
        }
        kelvin = t;
        liquid = liquidAt(t);
    }

    private double slopeAt(double t) {
        double h = 1.0e-4;
        double low = Math.max(SteamMath.MIN_KELVIN, t - h);
        return (energyAt(t + h) - energyAt(low)) / (t + h - low);
    }

    // ---------- leitura ----------

    public double kelvin() {
        return kelvin;
    }

    /** Pressao absoluta (Pa); zero no vaso vazio. */
    public double pressure() {
        if (mass == 0.0) {
            return 0.0;
        }
        return liquid > 0.0 ? SteamMath.saturationPressure(Math.min(kelvin, SteamMath.CRITICAL_KELVIN))
                : mass * SteamMath.GAS_CONSTANT * kelvin / spec.volumeM3();
    }

    public double massKg() {
        return mass;
    }

    public double liquidKg() {
        return liquid;
    }

    public double vaporKg() {
        return mass - liquid;
    }

    public double energyJoules() {
        return energy;
    }

    /** Fracao do volume ocupada por agua. */
    public double liquidFraction() {
        return liquid / SteamMath.LIQUID_DENSITY / spec.volumeM3();
    }

    /** Energia para aquecer o conteudo 1 K com o vaso fechado (J/K), incluindo a agua que evapora. */
    public double heatCapacity() {
        return mass == 0.0 ? 0.0 : slopeAt(kelvin);
    }

    /** Total solto pela valvula de alivio ou pela ruptura (kg). */
    public double ventedKg() {
        return ventedKg;
    }

    public double ventedJoules() {
        return ventedJoules;
    }

    public VesselStatus status() {
        if (ruptured) {
            return VesselStatus.RUPTURED;
        }
        double p = pressure();
        if (p > spec.reliefPressurePa() * (1.0 + 1.0e-9) && !reliefOpen) {
            return VesselStatus.OVERPRESSURE;
        }
        if (reliefOpen) {
            return VesselStatus.RELIEVING;
        }
        if (liquidFraction() < spec.lowLiquidFraction()) {
            return VesselStatus.LOW_WATER;
        }
        return p <= Constants.STANDARD_ATMOSPHERE ? VesselStatus.NO_PRESSURE : VesselStatus.NORMAL;
    }

    // ---------- agua e vapor ----------

    /** Quanta agua ainda cabe (kg). */
    public double liquidRoom() {
        return ruptured ? 0.0 : Math.max(0.0,
                spec.maxLiquidFraction() * spec.volumeM3() * SteamMath.LIQUID_DENSITY - liquid);
    }

    /** Trabalho (J) que a bomba precisa fornecer para injetar agua que esta em {@code sourcePa}. */
    public double pumpWork(double kilograms, double sourcePa) {
        return kilograms * Math.max(0.0, pressure() - sourcePa) / SteamMath.LIQUID_DENSITY;
    }

    /** Injeta agua; retorna quanto coube (kg). A energia que entra e a da agua mais o trabalho contra a pressao. */
    public double feedWater(double kilograms, double waterKelvin) {
        SteamMath.requireNonNegative(kilograms, "kilograms");
        if (!(waterKelvin >= SteamMath.MIN_KELVIN && waterKelvin <= SteamMath.CRITICAL_KELVIN)) {
            throw new IllegalArgumentException("Temperatura fora da faixa da agua: " + waterKelvin);
        }
        double accepted = Math.min(kilograms, liquidRoom());
        change(accepted, accepted * SteamMath.liquidEnthalpy(waterKelvin, pressure()));
        return accepted;
    }

    /** Alimenta a partir de um reservatorio da rede de fluidos, que deve conter agua. Retorna os kg transferidos. */
    public double feedFrom(FluidNetwork fluids, int nodeId, double kilograms) {
        SteamMath.requireNonNegative(kilograms, "kilograms");
        double t = fluids.contents(nodeId).kelvin();
        double taken = fluids.extract(nodeId, Math.min(kilograms, liquidRoom()));
        return feedWater(taken, t);
    }

    /** Retira agua do fundo. */
    public SteamFlow drainWater(double kilograms) {
        SteamMath.requireNonNegative(kilograms, "kilograms");
        SteamFlow f = new SteamFlow(Math.min(kilograms, liquid), SteamMath.liquidEnthalpy(kelvin, pressure()));
        change(-f.massKg(), -f.joules());
        return f;
    }

    /** Bombeia agua daqui para outro vaso (retorno de condensado); retorna o trabalho da bomba (J). */
    public double pumpWaterTo(SteamVessel target, double kilograms) {
        double source = pressure();
        SteamFlow f = drainWater(Math.min(kilograms, target.liquidRoom()));
        // se este vaso tem mais pressao, a agua passa sozinha: trabalho zero e entalpia conservada
        double work = target.pumpWork(f.massKg(), source);
        target.change(f.massKg(), f.joules() + work);
        return work;
    }

    /** Retira vapor, no maximo um quarto do que ha a cada chamada. */
    SteamFlow takeVapor(double kilograms) {
        SteamFlow f = new SteamFlow(Math.min(kilograms, MAX_VAPOR_DRAW * vaporKg()), SteamMath.vaporEnthalpy(kelvin));
        change(-f.massKg(), -f.joules());
        return f;
    }

    /** Recebe vapor (ou mistura umida) com a entalpia dada. */
    void receive(SteamFlow flow) {
        change(flow.massKg(), flow.joules());
    }

    /** Aquece ou esfria. O resfriamento para no ponto triplo; retorna o calor realmente trocado (J). */
    public double addHeat(double joules) {
        if (!Double.isFinite(joules)) {
            throw new IllegalArgumentException("joules nao finito");
        }
        if (mass == 0.0) {
            return 0.0;
        }
        double accepted = joules >= 0.0 ? joules : Math.max(joules, energyAt(SteamMath.MIN_KELVIN) - energy);
        change(0.0, accepted);
        return accepted;
    }

    private void change(double kilograms, double joules) {
        if (ruptured || (kilograms == 0.0 && joules == 0.0)) {
            return;
        }
        mass = Math.max(0.0, mass + kilograms);
        energy = Math.max(0.0, energy + joules);
        settle();
    }

    // ---------- troca de calor ----------

    /** Condutancia da parede aquecida (W/K): cai quando a agua nao a cobre. */
    public double wettedConductance(double fullWPerK) {
        SteamMath.requireNonNegative(fullWPerK, "fullWPerK");
        double wet = spec.lowLiquidFraction() == 0.0 ? (liquid > 0.0 ? 1.0 : 0.0)
                : Math.min(1.0, liquidFraction() / spec.lowLiquidFraction());
        return fullWPerK * (DRY_CONTACT + (1.0 - DRY_CONTACT) * wet);
    }

    /**
     * Troca calor com um corpo da rede termica durante {@code seconds}; retorna o que entrou no vaso (J; negativo =
     * saiu). Para uma caldeira usar {@link #wettedConductance}.
     */
    public double exchange(ThermalNetwork heat, int bodyId, double conductanceWPerK, double seconds) {
        if (mass == 0.0) {
            return 0.0;
        }
        double joules = addHeat(HeatTransferMath.twoBodyExchange(heat.heatCapacity(bodyId), heat.temperature(bodyId),
                heatCapacity(), kelvin, conductanceWPerK, seconds));
        if (joules != 0.0) {
            heat.addHeat(bodyId, -joules);
        }
        return joules;
    }

    /**
     * Resfria com agua (ou ar) corrente, como num condensador; retorna o calor levado pela corrente (J).
     *
     * @param uaWPerK condutancia de contato da serpentina
     */
    public double coolWithStream(double massFlowKgPerS, double specificHeatJPerKgK, double inletKelvin, double uaWPerK,
                                 double seconds) {
        SteamMath.requirePositive(inletKelvin, "inletKelvin");
        double conductance = HeatTransferMath.coolantStream(massFlowKgPerS, specificHeatJPerKgK, uaWPerK);
        if (mass == 0.0 || inletKelvin >= kelvin) {
            return 0.0;
        }
        return -addHeat(-HeatTransferMath.twoBodyExchange(heatCapacity(), kelvin, Double.POSITIVE_INFINITY, inletKelvin,
                conductance, seconds));
    }

    // ---------- protecao ----------

    /** Valvula de alivio e ruptura. Chamar uma vez por intervalo, depois das trocas. */
    public void protect(double seconds) {
        SteamMath.requireNonNegative(seconds, "seconds");
        int steps = (int) Math.max(1, Math.ceil(seconds / MAX_STEP_SECONDS));
        for (int i = 0; i < steps && !ruptured; i++) {
            double p = pressure();
            if (p >= spec.burstPressurePa()) {
                vent(new SteamFlow(mass, energy / mass));
                mass = 0.0;
                energy = 0.0;
                ruptured = true;
                reliefOpen = false;
                settle();
                return;
            }
            reliefOpen = spec.reliefAreaM2() > 0.0 && (p >= spec.reliefPressurePa()
                    || (reliefOpen && p > RELIEF_CLOSE_FRACTION * spec.reliefPressurePa()));
            if (!reliefOpen) {
                return;
            }
            vent(takeVapor(SteamMath.orificeFlow(spec.reliefAreaM2(), p, kelvin, Constants.STANDARD_ATMOSPHERE)
                    * seconds / steps));
        }
    }

    private void vent(SteamFlow f) {
        ventedKg += f.massKg();
        ventedJoules += f.joules();
    }
}

package com.mechanica.physics.buoyancy;

import com.mechanica.fluid.FluidProperties;
import com.mechanica.physics.Constants;

/**
 * Gas dentro de um compartimento; o resto do espaco e ar de fora. A pressao e a externa enquanto houver folga. Subindo, o
 * gas se expande; cheio o compartimento, o excesso sai pela valvula ou pela boca e nao volta.
 */
public final class GasCell {
    /** Inclinacao (cosseno) a partir da qual um balao aberto comeca a derramar; deitado, perde tudo. */
    private static final double SPILL_COSINE = 0.5;
    private static final double SAME_GAS = 1.0e-4;

    private final Compartment space;
    private final EnvelopeSpec spec;
    private final FluidProperties gas;
    private double mass;
    private double kelvin;

    /**
     * @param massKg estado salvo; 0 = so ar
     * @param kelvin temperatura salva; ignorada sem gas
     */
    public GasCell(Compartment space, EnvelopeSpec spec, FluidProperties gas, double massKg, double kelvin) {
        if (space == null || spec == null || gas == null || !gas.isGas()) {
            throw new IllegalArgumentException("Celula precisa de espaco, material e um gas");
        }
        if (!(massKg >= 0.0) || !(kelvin > 0.0) || !Double.isFinite(massKg + kelvin)) {
            throw new IllegalArgumentException("Estado invalido: " + massKg + " kg, " + kelvin + " K");
        }
        this.space = space;
        this.spec = spec;
        this.gas = gas;
        this.mass = massKg;
        this.kelvin = kelvin;
    }

    public Compartment space() {
        return space;
    }

    public FluidProperties gas() {
        return gas;
    }

    EnvelopeSpec spec() {
        return spec;
    }

    public double massKg() {
        return mass;
    }

    public double kelvin() {
        return kelvin;
    }

    /** Volume ocupado pelo gas (m³). */
    public double gasVolume(Atmosphere air) {
        return Math.min(space.volume(), mass * gas.specificGasConstant() * kelvin / air.pressurePa());
    }

    /** Quanto gas cabe na temperatura dada, antes de vazar (kg). */
    public double capacityKg(Atmosphere air, double atKelvin) {
        double pressure = air.pressurePa() + (space.open() ? 0.0 : spec.maxOverpressurePa());
        return pressure * space.volume() / (gas.specificGasConstant() * atKelvin);
    }

    /** Massa de tudo que esta dentro, gas e ar (kg). */
    public double contentsKg(Atmosphere air) {
        return mass + air.density() * (space.volume() - gasVolume(air));
    }

    /** Peso que o gas consegue erguer, ja descontado o dele (kg); negativo com gas mais denso que o ar. */
    public double liftKg(Atmosphere air) {
        return air.density() * gasVolume(air) - mass;
    }

    /** Injeta gas; retorna o que coube (kg). */
    public double fill(double kg, double gasKelvin, Atmosphere air) {
        if (!(kg >= 0.0) || !(gasKelvin > 0.0) || !Double.isFinite(kg + gasKelvin)) {
            throw new IllegalArgumentException("Injecao invalida: " + kg + " kg, " + gasKelvin + " K");
        }
        // massa m com temperatura T ocupa m·T: a soma dos m·T e o que limita, e nao depende da mistura
        double free = capacityKg(air, 1.0) - mass * kelvin;
        double taken = Math.clamp(free / gasKelvin, 0.0, kg);
        if (taken > 0.0) {
            kelvin = (mass * kelvin + taken * gasKelvin) / (mass + taken);
            mass += taken;
        }
        return taken;
    }

    /** Solta gas para descer; retorna o que saiu (kg). */
    public double vent(double kg) {
        if (!(kg >= 0.0)) {
            throw new IllegalArgumentException("Massa invalida: " + kg);
        }
        double out = Math.min(kg, mass);
        mass -= out;
        return out;
    }

    /**
     * Troca calor com o ambiente, recebe calor do queimador e solta o excesso.
     *
     * @param uprightness cosseno da inclinacao do veiculo (1 = em pe)
     * @return gas perdido (kg)
     */
    public double update(Atmosphere air, double heatWatts, double uprightness, double seconds) {
        if (!Double.isFinite(heatWatts) || !(seconds > 0.0) || !Double.isFinite(seconds) || !(Math.abs(uprightness) <= 1.0 + 1.0e-6)) {
            throw new IllegalArgumentException("Passo invalido");
        }
        boolean breathes = space.open() && Math.abs(gas.molarMass() - Atmosphere.AIR_MOLAR_MASS) < SAME_GAS;
        if (breathes) {
            // o balao de ar quente esta sempre cheio: esfriando, puxa ar de fora
            double room = Math.max(0.0, capacityKg(air, 1.0) - mass * kelvin) / air.kelvin();
            if (room > 0.0) {
                kelvin = (mass * kelvin + room * air.kelvin()) / (mass + room);
                mass += room;
            }
        }
        if (mass > 0.0) {
            exchangeHeat(air, heatWatts, seconds);
        }
        double hold = space.open() ? Math.clamp(uprightness / SPILL_COSINE, 0.0, 1.0) : 1.0;
        return vent(Math.max(0.0, mass - hold * capacityKg(air, kelvin)));
    }

    /** Solucao exata do aquecimento com perda proporcional a diferenca de temperatura. */
    private void exchangeHeat(Atmosphere air, double heatWatts, double seconds) {
        double loss = spec.heatLossWPerM2K() * space.skinArea() * gasVolume(air) / space.volume();
        double capacity = mass * gas.specificHeat();
        if (loss > 0.0) {
            double settled = air.kelvin() + heatWatts / loss;
            kelvin = settled + (kelvin - settled) * Math.exp(-loss * seconds / capacity);
        } else {
            kelvin += heatWatts * seconds / capacity;
        }
        kelvin = Math.clamp(kelvin, gas.minKelvin(), gas.maxKelvin());
    }

    /** Forca liquida do gas (N): empuxo de Arquimedes menos o peso dele. */
    double netLift(Atmosphere air) {
        return Constants.STANDARD_GRAVITY * liftKg(air);
    }
}

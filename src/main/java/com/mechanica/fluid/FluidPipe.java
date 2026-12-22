package com.mechanica.fluid;

/** Tubo da rede com seus comandos e a ultima vazao calculada. */
final class FluidPipe {
    final int id;
    final FluidNode from;
    final FluidNode to;
    final PipeSpec spec;
    double opening = 1.0;
    double pumpSpeed = 1.0;
    double massFlow;

    FluidPipe(int id, FluidNode from, FluidNode to, PipeSpec spec) {
        this.id = id;
        this.from = from;
        this.to = to;
        this.spec = spec;
    }

    boolean closed() {
        return opening == 0.0;
    }

    FlowLaw law() {
        return new FlowLaw(spec, from.fluid, 0.5 * (from.kelvin + to.kelvin), opening, pumpSpeed);
    }

    PipeState state() {
        FluidProperties fluid = from.fluid;
        double pIn = from.pressure();
        double pOut = to.pressure();
        double density = fluid.densityAt(0.5 * (pIn + pOut), 0.5 * (from.kelvin + to.kelvin));
        double volume = massFlow == 0.0 ? 0.0 : massFlow / density;
        double pump = 0.0;
        double re = 0.0;
        if (!closed()) {
            FlowLaw law = law();
            re = law.reynolds(massFlow);
            if (spec.pump() != null && massFlow > 0.0) {
                pump = Math.max(0.0, law.pumpGain(massFlow)) * volume / spec.pump().efficiency();
            }
        }
        double limit = spec.maxPressurePa() * (1.0 + 1.0e-9);
        return new PipeState(massFlow, volume, volume / spec.areaM2(), re, pIn - pOut, pump, pIn > limit || pOut > limit);
    }
}

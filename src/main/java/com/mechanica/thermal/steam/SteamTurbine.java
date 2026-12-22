package com.mechanica.thermal.steam;

import com.mechanica.physics.Constants;
import com.mechanica.physics.rotation.Rotation;

/**
 * Expande vapor de um vaso para outro (ou para a atmosfera) e o converte em trabalho no eixo. O que nao vira trabalho
 * segue no vapor de escape, entao a energia fecha em qualquer rotacao, inclusive com o eixo travado.
 *
 * <p>Uso com a rede mecanica: no com {@code spec.torque()} como fonte; a cada tick, {@link #run} com a velocidade do no
 * e {@code setInputPower(no, passo.inputWatts())}.
 */
public final class SteamTurbine {
    private static final double RESET_FRACTION = 0.9;

    private final TurbineSpec spec;
    private boolean tripped;

    public SteamTurbine(TurbineSpec spec, boolean tripped) {
        if (spec == null) {
            throw new IllegalArgumentException("spec obrigatoria");
        }
        this.spec = spec;
        this.tripped = tripped;
    }

    public TurbineSpec spec() {
        return spec;
    }

    /** Protecao de rotacao atuada (persistir). */
    public boolean tripped() {
        return tripped;
    }

    /**
     * @param condenser vaso de escape; nulo descarrega na atmosfera
     * @param omega velocidade do eixo no sentido da turbina (rad/s)
     * @param throttle abertura da valvula de vapor, de 0 a 1
     */
    public TurbineStep run(SteamVessel boiler, SteamVessel condenser, double omega, double throttle, double seconds) {
        SteamMath.requirePositive(seconds, "seconds");
        if (!(throttle >= 0.0 && throttle <= 1.0) || !Double.isFinite(omega)) {
            throw new IllegalArgumentException("throttle deve estar em [0, 1] e omega ser finito");
        }
        double limit = Rotation.rpmToRadPerSecond(spec.maxRpm());
        tripped = omega > limit || (tripped && omega > RESET_FRACTION * limit);
        if (tripped) {
            return idle(TurbineStep.Status.OVERSPEED_TRIP);
        }
        if (throttle == 0.0) {
            return idle(TurbineStep.Status.CLOSED);
        }
        double forward = Math.max(0.0, omega);
        int steps = (int) Math.ceil(seconds / SteamVessel.MAX_STEP_SECONDS);
        double dt = seconds / steps;
        double ideal = 0.0;
        double shaft = 0.0;
        double kilograms = 0.0;
        double joules = 0.0;
        for (int i = 0; i < steps; i++) {
            double p1 = boiler.pressure();
            double p2 = condenser == null ? Constants.STANDARD_ATMOSPHERE : condenser.pressure();
            if (p1 <= p2 || (condenser != null && condenser.status() == VesselStatus.RUPTURED)) {
                break;
            }
            double kelvin = boiler.kelvin();
            // expansao abaixo do ponto triplo nao faz sentido: um condensador vazio conta como o vacuo minimo da agua
            double drop = SteamMath.isentropicDrop(p1, kelvin, Math.max(p2, SteamMath.saturationPressure(SteamMath.MIN_KELVIN)));
            SteamFlow in = boiler.takeVapor(throttle * spec.flowCoefficient() * Math.sqrt((p1 - p2) * (p1 + p2) / kelvin) * dt);
            if (in.massKg() == 0.0) {
                break;
            }
            double available = in.massKg() * drop;
            double work = spec.torque().availableTorque(forward, available / dt) * forward * dt;
            SteamFlow out = new SteamFlow(in.massKg(), in.enthalpyJPerKg() - work / in.massKg());
            if (condenser != null) {
                condenser.receive(out);
            }
            ideal += available;
            shaft += work;
            kilograms += out.massKg();
            joules += out.joules();
        }
        return kilograms == 0.0 ? idle(TurbineStep.Status.NO_PRESSURE)
                : new TurbineStep(TurbineStep.Status.RUNNING, ideal / seconds, shaft, new SteamFlow(kilograms, joules / kilograms));
    }

    private static TurbineStep idle(TurbineStep.Status status) {
        return new TurbineStep(status, 0.0, 0.0, SteamFlow.NONE);
    }
}

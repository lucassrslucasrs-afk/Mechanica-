package com.mechanica.industrial.engine;

import com.mechanica.api.machine.MachineState;
import com.mechanica.industrial.machine.Machine;
import com.mechanica.industrial.machine.MachineEnvironment;
import com.mechanica.industrial.machine.MachineIssue;
import com.mechanica.mechanical.ClusterStatus;
import com.mechanica.mechanical.NodeState;
import com.mechanica.thermal.combustion.FireboxState;
import com.mechanica.thermal.combustion.FuelKind;
import com.mechanica.thermal.combustion.FuelSpec;
import com.mechanica.thermal.combustion.FuelSupply;
import java.util.Optional;

/**
 * Motor que queima combustivel e gira um eixo. Queima conforme a potencia que o eixo realmente entregou, entao girar sem
 * carga gasta pouco, e a energia no eixo nunca passa da do combustivel vezes o rendimento.
 */
public final class FuelEngine {
    private static final int MAX_ITEMS_PER_TICK = 64;

    private final Machine machine;
    private final EngineSpec spec;
    private FuelKind kind;
    private double remaining;

    public FuelEngine(Machine machine, EngineSpec spec, FireboxState fuel) {
        this.machine = machine;
        this.spec = spec;
        this.kind = fuel.kind();
        this.remaining = fuel.remainingJoules();
    }

    /**
     * @param issue motivo da parada; nulo se funciona
     * @param inputWatts potencia de entrada para o no da rede mecanica (0 = parado)
     * @param fuelJoules combustivel queimado
     */
    public record Step(MachineState state, MachineIssue issue, double inputWatts, double fuelJoules) {}

    public Machine machine() {
        return machine;
    }

    public EngineSpec spec() {
        return spec;
    }

    /** Combustivel em uso, para salvar. */
    public FireboxState fuelState() {
        return new FireboxState(kind, remaining, false);
    }

    /** @param shaft estado do no do motor depois do ultimo passo da rede */
    public Step tick(MachineEnvironment env, FuelSupply supply, NodeState shaft, double seconds) {
        double rated = spec.torque().ratedInputPower();
        double delivered = Math.max(0.0, shaft.powerWatts());
        double loadRatio = Math.max(0.0, shaft.powerWatts() > 0.0 ? shaft.shaftTorque() * Math.signum(shaft.omega()) : 0.0)
                / spec.torque().ratedTorque();
        Optional<MachineIssue> stop = machine.check(env);
        if (stop.isEmpty() && shaft.status() == ClusterStatus.JAMMED) {
            stop = Optional.of(MachineIssue.of(MachineIssue.Kind.JAMMED));
        }
        double burnt = 0.0;
        if (stop.isEmpty()) {
            double wanted = Math.clamp(delivered / spec.torque().efficiency(), spec.idleFraction() * rated, rated) * seconds;
            burnt = burn(wanted, supply);
            if (burnt < wanted) {
                stop = Optional.of(MachineIssue.of(MachineIssue.Kind.NO_FUEL));
            }
        }
        machine.count(burnt, burnt > 0.0 ? delivered * seconds : 0.0, 0L);
        machine.operated(env, burnt / seconds, burnt > 0.0 ? loadRatio : 0.0, seconds);
        if (stop.isPresent()) {
            return new Step(stop.get().state(), stop.get(), 0.0, burnt);
        }
        MachineState state = shaft.status() == ClusterStatus.OVERLOAD || shaft.status() == ClusterStatus.STALLED
                ? MachineState.OVERLOADED : MachineState.OPERATING;
        return new Step(state, null, machine.targetWatts() / machine.spec().ratedWatts() * rated, burnt);
    }

    private double burn(double joules, FuelSupply supply) {
        double burnt = 0.0;
        for (int items = 0; burnt < joules; ) {
            if (kind == null) {
                Optional<FuelSpec> next = supply.peek().filter(f -> f.kind().burns()); // lava aquece, mas nao queima
                if (next.isEmpty() || items++ >= MAX_ITEMS_PER_TICK) {
                    break;
                }
                supply.take();
                kind = next.get().kind();
                remaining = next.get().energyJoules();
            }
            double part = Math.min(remaining, joules - burnt);
            burnt += part;
            remaining -= part;
            if (!(remaining > 0.0)) {
                remaining = 0.0;
                kind = null;
            }
        }
        return burnt;
    }
}

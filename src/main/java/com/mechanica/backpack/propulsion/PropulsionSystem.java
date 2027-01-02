package com.mechanica.backpack.propulsion;

/**
 * O controlador da propulsao: recebe o pedido (fracao do empuxo maximo do modulo) e o que ha de energia eletrica, e devolve o
 * empuxo que de fato saiu, o que foi gasto e o estado para a tela. Nada sai de graca: o vapor gasta calor e agua, a turbina
 * gasta combustivel, as ventoinhas gastam energia das baterias.
 */
public final class PropulsionSystem {
    private PropulsionSystem() {}

    /** Partes da hibrida: turbina de 2,5 kN e ventoinhas de 1,5 kN, com teto de 3,5 kN juntas. */
    public static final double HYBRID_JET = 2_500.0;
    public static final double HYBRID_FANS = 1_500.0;
    /** A turbina da hibrida carrega as baterias com 400 W quando estao abaixo de 90% (alternador, 25% de rendimento). */
    public static final double ALTERNATOR_W = 400.0;
    public static final double ALTERNATOR_EFFICIENCY = 0.25;

    public enum Status { NO_WATER, NO_FUEL, NO_ENERGY, HEATING, PRODUCING, LOW_PRESSURE, READY, ACTIVE, COOLING, OVERHEAT }

    /**
     * @param watts potencia eletrica que as baterias ainda fornecem (W)
     * @param joules energia eletrica disponivel (J)
     * @param charge fracao de carga das baterias (0 a 1), para o alternador da hibrida
     * @param burner ha combustivel solido queimando na fornalha
     * @param electricFirst na hibrida, as ventoinhas sao a fonte principal
     */
    public record Supply(double watts, double joules, double charge, boolean burner, boolean electricFirst) {}

    /**
     * @param thrust empuxo que saiu (N)
     * @param available empuxo que sairia agora a toda (N)
     * @param electricJ energia tirada das baterias (negativa: devolvida pelo alternador)
     * @param limited protecao termica da turbina ligada
     */
    public record Result(PropulsionState state, double thrust, double available, double electricJ, Status status, boolean limited) {}

    public static Result step(PropulsionKind kind, PropulsionState s, double want, Supply in, boolean limited, double dt) {
        want = Math.clamp(want, 0.0, 1.0);
        return switch (kind) {
            case STEAM -> steam(s, want, in, dt);
            case ELECTRIC -> electric(s, want, in, dt);
            case FUEL -> fuel(s, want, limited, dt);
            case HYBRID -> hybrid(s, want, in, limited, dt);
        };
    }

    private static Result steam(PropulsionState s, double want, Supply in, double dt) {
        double max = PropulsionKind.STEAM.maxThrust();
        double available = SteamBoiler.available(s, max);
        double thrust = Math.min(want * max, available);
        PropulsionState next = SteamBoiler.step(s, thrust, in.burner(), dt);
        double bar = SteamBoiler.bar(next.boilerK());
        Status st;
        if (next.water() <= 0.0) {
            st = Status.NO_WATER;
        } else if (thrust > 0.0) {
            st = Status.ACTIVE;
        } else if (want > 0.0 && bar < SteamBoiler.MIN_BAR) {
            st = Status.LOW_PRESSURE;
        } else if (!in.burner() || next.burnJ() <= 0.0) {
            st = next.boilerK() > PropulsionState.AMBIENT + 10.0 ? Status.COOLING : Status.NO_FUEL;
        } else if (bar < SteamBoiler.MIN_BAR) {
            st = Status.HEATING;
        } else if (bar < SteamBoiler.RATED_BAR - 0.5) {
            st = Status.PRODUCING;
        } else {
            st = Status.READY;
        }
        return new Result(next, thrust, SteamBoiler.available(next, max), 0.0, st, false);
    }

    private static Result electric(PropulsionState s, double want, Supply in, double dt) {
        double max = PropulsionKind.ELECTRIC.maxThrust();
        double available = ElectricFans.available(max, in.watts(), in.joules(), dt);
        double thrust = Math.min(want * max, available);
        Status st = thrust > 0.0 ? Status.ACTIVE : available <= 0.0 ? Status.NO_ENERGY : Status.READY;
        return new Result(s, thrust, available, ElectricFans.watts(thrust) * dt, st, false);
    }

    private static Result fuel(PropulsionState s, double want, boolean limited, double dt) {
        double max = PropulsionKind.FUEL.maxThrust();
        boolean lim = MicroTurbine.limited(s, limited);
        PropulsionState next = MicroTurbine.step(s, want, max, lim, dt);
        double thrust = MicroTurbine.thrust(next, max);
        Status st = next.tankKg() <= 0.0 ? Status.NO_FUEL : lim ? Status.OVERHEAT : thrust > 1.0 ? Status.ACTIVE : Status.READY;
        return new Result(next, thrust, next.tankKg() <= 0.0 ? 0.0 : max * MicroTurbine.ceiling(next, lim), 0.0, st, lim);
    }

    private static Result hybrid(PropulsionState s, double want, Supply in, boolean limited, double dt) {
        double request = want * PropulsionKind.HYBRID.maxThrust();
        double fansMax = ElectricFans.available(HYBRID_FANS, in.watts(), in.joules(), dt);
        boolean lim = MicroTurbine.limited(s, limited);
        PropulsionState next;
        double jet;
        double fans;
        if (in.electricFirst()) {
            fans = Math.min(request, fansMax);
            next = MicroTurbine.step(s, (request - fans) / HYBRID_JET, HYBRID_JET, lim, dt);
            jet = Math.min(MicroTurbine.thrust(next, HYBRID_JET), request - fans);
        } else {
            next = MicroTurbine.step(s, Math.min(request, HYBRID_JET) / HYBRID_JET, HYBRID_JET, lim, dt);
            jet = Math.min(MicroTurbine.thrust(next, HYBRID_JET), request);
            fans = Math.min(request - jet, fansMax); // as ventoinhas cobrem a turbina girando, quente ou sem combustivel
        }
        double electricJ = ElectricFans.watts(fans) * dt;
        if (next.spool() > 0.2 && next.tankKg() > 0.0 && in.charge() < 0.9) {
            electricJ -= ALTERNATOR_W * dt;
            double extra = ALTERNATOR_W * dt / (ALTERNATOR_EFFICIENCY * next.tankLhv());
            next = next.withTank(Math.max(0.0, next.tankKg() - extra), next.tankLhv());
        }
        double thrust = jet + fans;
        double available = Math.min(PropulsionKind.HYBRID.maxThrust(), (next.tankKg() <= 0.0 ? 0.0 : HYBRID_JET * MicroTurbine.ceiling(next, lim)) + fansMax);
        Status st = thrust > 1.0 ? (lim ? Status.OVERHEAT : Status.ACTIVE) : available <= 0.0 ? (next.tankKg() <= 0.0 ? Status.NO_FUEL : Status.NO_ENERGY)
                : lim ? Status.OVERHEAT : Status.READY;
        return new Result(next, thrust, available, electricJ, st, lim);
    }
}

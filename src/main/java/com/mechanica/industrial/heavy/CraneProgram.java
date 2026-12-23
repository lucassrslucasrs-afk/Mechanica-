package com.mechanica.industrial.heavy;

import com.mechanica.industrial.machine.MachineIssue;
import com.mechanica.physics.Constants;
import java.util.Optional;

/**
 * Guindaste: pega o bloco que aparece no ponto de carga e o empilha no de descarga. A carga sobe antes de girar e so desce no
 * lugar. As poses sao em relacao ao mundo.
 */
public final class CraneProgram extends ArmProgram {
    /** Blocos empilhados no destino, no maximo. */
    public static final int STACK = 4;
    /** Menos armacoes que isto nao seguram a lanca. */
    public static final int MIN_MAST = 3;
    public static final int MAX_MAST = 16;
    /** Carga maxima (kg). */
    public static final double CAPACITY_KG = 2_000.0;
    /** Alcance alem da altura do mastro (blocos). */
    private static final int EXTRA_REACH = 4;
    private static final double MIN_REACH = 1.0;
    /** Quanto a carga pode ficar abaixo do guindaste (blocos). */
    public static final int MAX_DROP = 16;
    private static final double MOVE_JOULES_PER_METER = 1_000.0;
    private static final double HOOK_JOULES = 1_500.0;
    private static final double EFFICIENCY = 0.6;
    /** O gancho pega o bloco por cima, e o cabo tem ao menos isto abaixo da lanca (m). */
    private static final double TRAVEL_CLEARANCE = 1.0;

    /** Posicao em relacao ao bloco do guindaste. */
    public record Spot(int x, int y, int z) {
        ArmPose top(double grip) {
            return ArmPose.at(x, y + 1.0, z, grip);
        }
    }

    /** O mundo em volta. */
    public interface Yard {
        /** Massa do bloco no ponto de carga (kg), ou NaN se nao ha o que pegar. */
        double load(Spot at);

        boolean isFree(Spot at);

        /** Massa pendurada, ou zero. */
        double hanging();

        /** Prende o bloco; falso se nao foi possivel. */
        boolean grab(Spot at);

        /** Solta no lugar; falso se nao foi possivel. */
        boolean release(Spot at);
    }

    private final Yard yard;
    private Spot from;
    private Spot to;
    private int mast;
    private boolean destinationFull;

    public CraneProgram(Yard yard) {
        super(new ArmPose(0.0, 2.0, 1.0, 0.0));
        this.yard = yard;
    }

    /** O que ha de errado com um ponto. */
    public enum Problem {
        NONE,
        TOO_FAR,
        TOO_CLOSE,
        TOO_HIGH,
        TOO_LOW
    }

    public static Problem check(Spot s, int mast) {
        double reach = Math.hypot(s.x, s.z);
        return reach < MIN_REACH ? Problem.TOO_CLOSE : reach > reach(mast) ? Problem.TOO_FAR : s.y + 1.0 > travelHeight(mast) - 1.0 ? Problem.TOO_HIGH
                : s.y < -MAX_DROP ? Problem.TOO_LOW : Problem.NONE;
    }

    public static int reach(int mast) {
        return mast + EXTRA_REACH;
    }

    /** Altura do gancho ao girar (m). */
    static double travelHeight(int mast) {
        return mast + 1.0 - TRAVEL_CLEARANCE;
    }

    public void setRoute(Spot pickup, Spot dropoff) {
        from = pickup;
        to = dropoff;
    }

    public void setMast(int blocks) {
        mast = blocks;
    }

    public Spot pickup() {
        return from;
    }

    public Spot dropoff() {
        return to;
    }

    /** Pode trabalhar: tem mastro e os dois pontos ao alcance dele. */
    public boolean ready() {
        return mast >= MIN_MAST && from != null && to != null && check(from, mast) == Problem.NONE && check(to, mast) == Problem.NONE;
    }

    /** Parado porque o destino esta cheio, e nao por falta de carga. */
    public boolean destinationFull() {
        return destinationFull;
    }

    /** Primeiro lugar livre da pilha; nulo se esta cheia. */
    private Spot place() {
        for (int i = 0; i < STACK; i++) {
            Spot s = new Spot(to.x, to.y + i, to.z);
            if (check(s, mast) != Problem.NONE) {
                return null;
            }
            if (yard.isFree(s)) {
                return s;
            }
        }
        return null;
    }

    @Override
    protected Optional<Step> plan() {
        destinationFull = false;
        if (!ready()) {
            return Optional.empty();
        }
        boolean loaded = yard.hanging() > 0.0;
        Spot free = place();
        if (free == null || !loaded && Double.isNaN(yard.load(from))) {
            destinationFull = free == null && (loaded || !Double.isNaN(yard.load(from)));
            return Optional.empty();
        }
        Spot goal = loaded ? free : from;
        ArmPose over = goal.top(loaded ? 1.0 : 0.0);
        ArmPose now = from();
        if (now.equals(over)) {
            return Optional.of(new Step(loaded ? "release" : "grab", goal.toString(), over.withGrip(loaded ? 0.0 : 1.0), HOOK_JOULES, loaded ? yard.hanging() : yard.load(from), 0.0));
        }
        ArmPose high = over.withHeight(travelHeight(mast));
        if (now.equals(high)) {
            return Optional.of(move("lower", goal, over));
        }
        if (now.height() == travelHeight(mast)) {
            return Optional.of(move("turn", goal, high));
        }
        return Optional.of(move("raise", goal, new ArmPose(now.turn(), now.reach(), travelHeight(mast), loaded ? 1.0 : 0.0)));
    }

    private Step move(String name, Spot goal, ArmPose pose) {
        double lift = Math.max(0.0, pose.height() - from().height()) * yard.hanging() * Constants.STANDARD_GRAVITY / EFFICIENCY;
        return new Step(name, goal.toString(), pose, MOVE_JOULES_PER_METER * from().distance(pose) + lift, yard.hanging(), 0.0);
    }

    @Override
    protected boolean stillValid(Step current) {
        if (!ready()) {
            return false;
        }
        Spot goal = yard.hanging() > 0.0 ? place() : Double.isNaN(yard.load(from)) ? null : from;
        return goal != null && current.target().equals(goal.toString());
    }

    @Override
    protected void done(Step finished) {
        if (finished.name().equals("grab")) {
            yard.grab(from);
        } else if (finished.name().equals("release")) {
            yard.release(place());
        }
    }
}

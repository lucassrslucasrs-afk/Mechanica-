package com.mechanica.industrial.production;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** O que esta segurando a producao, do mais grave ao menos. */
public final class Diagnosis {
    public enum Kind {
        /** Maquinas esperando alguem. */
        BROKEN(Activity.BROKEN, 1.0),
        UNPOWERED(Activity.UNPOWERED, 0.9),
        /** Falta escoar o que sai. */
        BLOCKED(Activity.BLOCKED, 0.8),
        /** Falta material. */
        STARVED(Activity.STARVED, 0.7),
        /** Trabalha sem parar enquanto outras esperam: e ela que limita a linha. */
        AT_CAPACITY(Activity.WORKING, 0.6);

        private final Activity activity;
        private final double weight;

        Kind(Activity activity, double weight) {
            this.activity = activity;
            this.weight = weight;
        }
    }

    /** @param share parte do tempo recente */
    public record Finding<K>(Kind kind, K type, double share) {}

    /** Parte do tempo a partir da qual uma parada conta. */
    private static final double NOTICEABLE = 0.2;
    /** Parte do tempo a partir da qual uma maquina nao tem folga. */
    private static final double SATURATED = 0.95;

    private Diagnosis() {}

    public static <K> List<Finding<K>> of(List<MachineGroup<K>> groups) {
        List<Finding<K>> out = new ArrayList<>();
        // espera por outra maquina: sem material, ou sem onde por o que fez
        boolean waiting = groups.stream().anyMatch(g -> g.share(Activity.STARVED) + g.share(Activity.BLOCKED) >= NOTICEABLE && active(g));
        for (MachineGroup<K> g : groups) {
            for (Kind kind : Kind.values()) {
                double share = g.share(kind.activity);
                boolean found = switch (kind) {
                    case BROKEN, UNPOWERED, BLOCKED -> share >= NOTICEABLE;
                    case STARVED -> share >= NOTICEABLE && active(g); // uma linha parada de proposito nao e gargalo
                    case AT_CAPACITY -> share >= SATURATED && waiting && g.jobsPerMinute() > 0.0;
                };
                if (found) {
                    out.add(new Finding<>(kind, g.type(), share));
                }
            }
        }
        out.sort(Comparator.comparingDouble((Finding<K> f) -> f.kind().weight * f.share()).reversed());
        return out;
    }

    /** Trabalhou em algum momento recente. */
    private static boolean active(MachineGroup<?> g) {
        return g.share(Activity.WORKING) > 0.0;
    }
}

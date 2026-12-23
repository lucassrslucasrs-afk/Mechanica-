package com.mechanica.industrial.machine;

import com.mechanica.materials.component.ComponentKind;
import com.mechanica.materials.wear.WearProfile;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Tudo o que uma maquina declara. So a potencia e obrigatoria: uma maquina sem condicoes, componentes, aquecimento ou
 * desgaste simplesmente nao os declara.
 *
 * @param ports entradas e saidas
 * @param ratedWatts potencia nominal
 * @param minPowerFraction fracao da nominal abaixo da qual nao trabalha
 * @param batchKg maior quantidade por vez; infinito = sem limite
 * @param strengthPascals maior resistencia de material que ela vence; infinito = nao se aplica
 * @param components pecas que precisam estar instaladas
 * @param thermal nulo = nao esquenta
 * @param wear nulo = nao se desgasta
 */
public record MachineSpec(List<MachinePort> ports, double ratedWatts, double minPowerFraction, double batchKg, double strengthPascals,
                          List<OperatingCondition> conditions, Map<ComponentKind, Integer> components, Set<MachineControl> controls,
                          MachineThermal thermal, WearProfile wear) {
    public MachineSpec {
        ports = List.copyOf(ports);
        conditions = List.copyOf(conditions);
        components = Map.copyOf(components);
        controls = Set.copyOf(controls);
        if (!(ratedWatts > 0.0) || !Double.isFinite(ratedWatts) || !(minPowerFraction >= 0.0 && minPowerFraction <= 1.0)
                || !(batchKg > 0.0) || !(strengthPascals > 0.0)) {
            throw new IllegalArgumentException("Maquina invalida");
        }
        Set<String> names = new HashSet<>();
        for (MachinePort p : ports) {
            if (!names.add(p.name())) {
                throw new IllegalArgumentException("Porta repetida: " + p.name());
            }
        }
        if (components.values().stream().anyMatch(n -> n < 1)) {
            throw new IllegalArgumentException("Quantidade de componentes deve ser >= 1");
        }
    }

    public List<MachinePort> inputs() {
        return ports.stream().filter(p -> p.flow() == MachinePort.Flow.INPUT).toList();
    }

    public List<MachinePort> outputs() {
        return ports.stream().filter(p -> p.flow() == MachinePort.Flow.OUTPUT).toList();
    }

    public static Builder builder(double ratedWatts) {
        return new Builder(ratedWatts);
    }

    /** Monta uma declaracao; o que nao for chamado nao se aplica a maquina. */
    public static final class Builder {
        private final double ratedWatts;
        private final List<MachinePort> ports = new ArrayList<>();
        private final List<OperatingCondition> conditions = new ArrayList<>();
        private final Map<ComponentKind, Integer> components = new EnumMap<>(ComponentKind.class);
        private final Set<MachineControl> controls = EnumSet.of(MachineControl.SWITCH);
        private double minPowerFraction;
        private double batchKg = Double.POSITIVE_INFINITY;
        private double strengthPascals = Double.POSITIVE_INFINITY;
        private MachineThermal thermal;
        private WearProfile wear;

        private Builder(double ratedWatts) {
            this.ratedWatts = ratedWatts;
        }

        public Builder port(MachinePort p) {
            ports.add(p);
            return this;
        }

        public Builder condition(OperatingCondition c) {
            conditions.add(c);
            return this;
        }

        public Builder component(ComponentKind kind, int count) {
            components.merge(kind, count, Integer::sum);
            return this;
        }

        public Builder control(MachineControl c) {
            controls.add(c);
            return this;
        }

        public Builder minPower(double fraction) {
            minPowerFraction = fraction;
            return this;
        }

        public Builder capacity(double kg, double pascals) {
            batchKg = kg;
            strengthPascals = pascals;
            return this;
        }

        public Builder thermal(MachineThermal t) {
            thermal = t;
            return this;
        }

        public Builder wear(WearProfile w) {
            wear = w;
            return this;
        }

        public MachineSpec build() {
            return new MachineSpec(ports, ratedWatts, minPowerFraction, batchKg, strengthPascals, conditions, components, controls, thermal, wear);
        }
    }
}

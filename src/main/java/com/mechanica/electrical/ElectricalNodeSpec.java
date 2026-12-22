package com.mechanica.electrical;

import com.mechanica.physics.electrical.SourceModel;

/**
 * No da rede: ponto de ligacao de cabos, com fonte e/ou carga opcionais. Uma fonte tem resistencia interna
 * efetiva de pelo menos {@link #MIN_SOURCE_RESISTANCE} (fontes ideais tornariam o sistema singular).
 */
public record ElectricalNodeSpec(SourceModel source, ElectricalLoad load) {
    public static final double MIN_SOURCE_RESISTANCE = 1.0e-6;

    public static ElectricalNodeSpec junction() {
        return new ElectricalNodeSpec(null, null);
    }

    public static ElectricalNodeSpec source(SourceModel source) {
        if (source == null) {
            throw new IllegalArgumentException("source obrigatoria");
        }
        return new ElectricalNodeSpec(source, null);
    }

    public static ElectricalNodeSpec load(ElectricalLoad load) {
        if (load == null) {
            throw new IllegalArgumentException("load obrigatoria");
        }
        return new ElectricalNodeSpec(null, load);
    }

    public ElectricalNodeSpec withSource(SourceModel s) {
        return new ElectricalNodeSpec(s, load);
    }

    public ElectricalNodeSpec withLoad(ElectricalLoad l) {
        return new ElectricalNodeSpec(source, l);
    }
}

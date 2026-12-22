package com.mechanica.materials.component;

import com.mechanica.api.component.ComponentType;
import com.mechanica.api.network.NetworkDomain;
import com.mechanica.materials.strength.FailureMode;

/**
 * Tipos de componentes industriais (Modulo 08) com suas caracteristicas de categoria: dominio de rede,
 * padrao de conexao, comportamento de falha e vida de projeto.
 *
 * <p>Vidas de projeto (horas de operacao nominal) sao valores de GAMEPLAY: longas o bastante para nao
 * exigir manutencao constante, curtas o bastante para que o desgaste importe em sessoes longas.
 */
public enum ComponentKind {
    BEARING("bearing", NetworkDomain.MECHANICAL, ConnectionPattern.AXIAL_ENDS, FailureMode.SEIZE, 20),
    JOURNAL_BEARING("journal_bearing", NetworkDomain.MECHANICAL, ConnectionPattern.AXIAL_ENDS, FailureMode.SEIZE, 20),
    SHAFT("shaft", NetworkDomain.MECHANICAL, ConnectionPattern.AXIAL_ENDS, FailureMode.BREAK, 100),
    GEAR("gear", NetworkDomain.MECHANICAL, ConnectionPattern.ALL_FACES, FailureMode.BREAK, 40),
    BELT("belt", NetworkDomain.MECHANICAL, ConnectionPattern.RADIAL_SIDES, FailureMode.SLIP, 15),
    PULLEY("pulley", NetworkDomain.MECHANICAL, ConnectionPattern.ALL_FACES, FailureMode.BREAK, 60),
    CHAIN("chain", NetworkDomain.MECHANICAL, ConnectionPattern.RADIAL_SIDES, FailureMode.BREAK, 30),
    SPRING("spring", NetworkDomain.MECHANICAL, ConnectionPattern.AXIAL_ENDS, FailureMode.BREAK, 25),
    PISTON("piston", NetworkDomain.MECHANICAL, ConnectionPattern.AXIAL_ENDS, FailureMode.BREAK, 30),
    VALVE("valve", NetworkDomain.FLUID, ConnectionPattern.AXIAL_ENDS, FailureMode.LEAK, 40),
    CONDUCTOR("conductor", NetworkDomain.ELECTRICAL, ConnectionPattern.ALL_FACES, FailureMode.BURN_OUT, 200),
    INSULATOR("insulator", NetworkDomain.ELECTRICAL, ConnectionPattern.AXIAL_ENDS, FailureMode.BURN_OUT, 200),
    RESERVOIR("reservoir", NetworkDomain.FLUID, ConnectionPattern.ALL_FACES, FailureMode.LEAK, 200);

    private final String id;
    private final NetworkDomain domain;
    private final ConnectionPattern connectionPattern;
    private final FailureMode failureMode;
    private final double ratedLifeHours;
    private final ComponentType componentType;

    ComponentKind(String id, NetworkDomain domain, ConnectionPattern pattern, FailureMode failureMode, double ratedLifeHours) {
        this.id = id;
        this.domain = domain;
        this.connectionPattern = pattern;
        this.failureMode = failureMode;
        this.ratedLifeHours = ratedLifeHours;
        this.componentType = new ComponentType("component.mechanica." + id);
    }

    /** Caminho de id (usado no registry e em traducoes). */
    public String id() {
        return id;
    }

    public NetworkDomain domain() {
        return domain;
    }

    public ConnectionPattern connectionPattern() {
        return connectionPattern;
    }

    public FailureMode failureMode() {
        return failureMode;
    }

    public double ratedLifeSeconds() {
        return ratedLifeHours * 3600.0;
    }

    /** Elemento do registry de componentes (mesma instancia usada por {@code ModComponentTypes}). */
    public ComponentType componentType() {
        return componentType;
    }
}

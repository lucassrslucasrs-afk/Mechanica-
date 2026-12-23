package com.mechanica.industrial.modular;

import java.util.Locale;

/** Blocos que compoem uma maquina modular. */
public enum ModuleKind {
    /** Estrutura: sustenta os outros modulos. */
    CASING,
    /** Queima combustivel. */
    BURNER,
    /** Transforma gases quentes em rotacao. */
    TURBINE,
    COOLING,
    /** Mancal: define o torque que o eixo aguenta. */
    BEARING,
    /** Acionamento: multiplica o ritmo de uma maquina de processamento. */
    DRIVE;

    public String id() {
        return name().toLowerCase(Locale.ROOT) + "_module";
    }
}

package com.mechanica.materials.component;

import com.mechanica.api.network.Axis;
import com.mechanica.api.network.Face;

/** Quais faces de um componente podem se ligar, dado o eixo de orientacao do componente. */
public enum ConnectionPattern {
    /** Apenas as duas extremidades ao longo do eixo (eixos, rolamentos, valvulas em linha). */
    AXIAL_ENDS,
    /** Apenas as faces laterais, perpendiculares ao eixo (correias, correntes). */
    RADIAL_SIDES,
    /** Todas as faces (engrenagens, polias, cabos, reservatorios). */
    ALL_FACES;

    public boolean canConnect(Axis componentAxis, Face face) {
        return switch (this) {
            case AXIAL_ENDS -> face.axis() == componentAxis;
            case RADIAL_SIDES -> face.axis() != componentAxis;
            case ALL_FACES -> true;
        };
    }
}

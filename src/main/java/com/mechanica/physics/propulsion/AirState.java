package com.mechanica.physics.propulsion;

import com.mechanica.physics.math.MathUtil;
import org.joml.Vector3d;
import org.joml.Vector3dc;

/**
 * Ar em volta do veiculo.
 *
 * @param density kg/m³ (0 = vacuo)
 * @param wind velocidade do ar no mundo (m/s)
 */
public record AirState(double density, Vector3dc wind) {
    /** Ar ao nivel do mar, 15 °C. */
    public static final double SEA_LEVEL_DENSITY = 1.225;
    /** Altura em que a densidade cai a 1/e (m), atmosfera isotermica. */
    private static final double SCALE_HEIGHT = 8500.0;

    public AirState {
        if (!(density >= 0.0) || !Double.isFinite(density)) {
            throw new IllegalArgumentException("Densidade do ar invalida: " + density);
        }
        wind = new Vector3d(MathUtil.requireFinite(wind, "wind"));
    }

    /**
     * Ar parado numa altitude.
     *
     * @param factor multiplicador da densidade real. 1 e fisico; maior e um ajuste de GAMEPLAY, que da mais empuxo e mais
     *               arrasto para a mesma potencia
     */
    public static AirState still(double metersAboveSea, double factor) {
        return new AirState(factor * SEA_LEVEL_DENSITY * Math.exp(-metersAboveSea / SCALE_HEIGHT), new Vector3d());
    }
}

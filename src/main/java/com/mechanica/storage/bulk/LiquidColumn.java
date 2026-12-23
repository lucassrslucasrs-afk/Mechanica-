package com.mechanica.storage.bulk;

import com.mechanica.physics.Constants;

/** Pressao no fundo de reservatorios empilhados, de um metro cada. */
public final class LiquidColumn {
    private LiquidColumn() {}

    /**
     * @param density kg/m³; gases mais leves que o ar contam como zero
     * @param heightMeters altura de liquido acima do fundo
     * @return pressao absoluta (Pa)
     */
    public static double bottomPressure(double density, double heightMeters) {
        return Constants.STANDARD_ATMOSPHERE + Math.max(0.0, density) * Constants.STANDARD_GRAVITY * heightMeters;
    }
}

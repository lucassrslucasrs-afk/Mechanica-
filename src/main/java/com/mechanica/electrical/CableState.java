package com.mechanica.electrical;

/**
 * Estado de um cabo. {@code currentAmperes} e positiva de {@code a} para {@code b} (nos como em connect(a, b)).
 *
 * @param loadingFraction |corrente| / corrente maxima (> 1 = sobrecarregado)
 */
public record CableState(double currentAmperes, double lossWatts, double loadingFraction, boolean overloaded) {
    public static final CableState IDLE = new CableState(0, 0, 0, false);
}

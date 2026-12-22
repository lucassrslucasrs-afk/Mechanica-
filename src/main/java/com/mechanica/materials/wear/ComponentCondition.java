package com.mechanica.materials.wear;

/** Condicao diagnosticavel de um componente, derivada do desgaste efetivo em [0, 1]. */
public enum ComponentCondition {
    /** desgaste efetivo < 0,05 */
    NEW,
    /** < 0,50 */
    GOOD,
    /** < 0,85 */
    WORN,
    /** < 1,00: ainda opera, com alerta */
    CRITICAL,
    /** >= 1,00: nao opera ate ser reparado/substituido */
    INOPERABLE;

    /** Limiares de gameplay (a rebalancear no Modulo 54). */
    public static final double NEW_BELOW = 0.05;
    public static final double GOOD_BELOW = 0.50;
    public static final double WORN_BELOW = 0.85;

    public static ComponentCondition classify(double effectiveWear) {
        if (effectiveWear >= 1.0) {
            return INOPERABLE;
        }
        if (effectiveWear >= WORN_BELOW) {
            return CRITICAL;
        }
        if (effectiveWear >= GOOD_BELOW) {
            return WORN;
        }
        if (effectiveWear >= NEW_BELOW) {
            return GOOD;
        }
        return NEW;
    }
}

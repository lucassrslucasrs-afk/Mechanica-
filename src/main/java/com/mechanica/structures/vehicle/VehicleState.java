package com.mechanica.structures.vehicle;

/** Estado de operacao. */
public enum VehicleState {
    OFF,
    /** Motores ganhando rotacao. */
    STARTING,
    /** Ligado e parado. */
    READY,
    OPERATING;

    /** Avisos, que podem aparecer juntos em qualquer estado. */
    public enum Warning {
        /** Asa inclinada demais em relacao ao ar: perdeu sustentacao. */
        STALL,
        /** A sustentacao maxima nao segura o peso. */
        OVERWEIGHT,
        /** A fonte nao da a potencia pedida. */
        LOW_POWER,
        UNMANNED
    }

    public String translationKey() {
        return "vehicle.mechanica.state." + name().toLowerCase(java.util.Locale.ROOT);
    }
}

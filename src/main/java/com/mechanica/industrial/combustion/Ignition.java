package com.mechanica.industrial.combustion;

import com.mechanica.thermal.combustion.FuelKind;

/**
 * Como o motor queima, decidido pelos cabecotes. Valores de gameplay, em ordem de grandeza de motores de verdade.
 *
 * @param kilowattsPerCylinder potencia de um cilindro no giro nominal
 * @param efficiency combustivel -> eixo
 * @param crankRpm giro nominal do virabrequim; o acoplamento tem reducao interna ate o giro dos eixos do mundo
 */
public enum Ignition {
    /** Vela: gira alto, rende menos. Gasolina ou biocombustivel. */
    SPARK(16.0, 0.28, 3000.0),
    /** Injetor: gira baixo, mais torque e rendimento. Diesel ou biocombustivel. */
    DIESEL(20.0, 0.36, 1800.0);

    private final double kilowattsPerCylinder;
    private final double efficiency;
    private final double crankRpm;

    Ignition(double kilowattsPerCylinder, double efficiency, double crankRpm) {
        this.kilowattsPerCylinder = kilowattsPerCylinder;
        this.efficiency = efficiency;
        this.crankRpm = crankRpm;
    }

    public double kilowattsPerCylinder() {
        return kilowattsPerCylinder;
    }

    public double efficiency() {
        return efficiency;
    }

    public double crankRpm() {
        return crankRpm;
    }

    /** Se o motor queima este combustivel. */
    public boolean burns(FuelKind fuel) {
        return switch (fuel) {
            case GASOLINE -> this == SPARK;
            case DIESEL -> this == DIESEL;
            case BIOFUEL -> true;
            default -> false;
        };
    }

    /** O biocombustivel serve nos dois, mas rende menos que o combustivel certo. */
    public double powerWith(FuelKind fuel) {
        return fuel == FuelKind.BIOFUEL ? BIOFUEL_POWER : 1.0;
    }

    private static final double BIOFUEL_POWER = 0.85;
}

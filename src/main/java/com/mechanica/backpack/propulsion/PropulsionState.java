package com.mechanica.backpack.propulsion;

/**
 * O estado fisico guardado no peitoral: agua e temperatura da caldeira com o calor que ainda resta do combustivel na fornalha,
 * o tanque e a temperatura da turbina e a rotacao dela (0 a 1).
 *
 * @param water agua na caldeira (kg)
 * @param boilerK temperatura da caldeira (K)
 * @param burnJ calor que ainda sai do combustivel solido ja na fornalha (J)
 * @param tankKg combustivel liquido no tanque (kg)
 * @param tankLhv poder calorifico do que esta no tanque (J/kg)
 * @param engineK temperatura da turbina (K)
 * @param spool rotacao da turbina (0 a 1)
 */
public record PropulsionState(double water, double boilerK, double burnJ, double tankKg, double tankLhv, double engineK, double spool) {
    public static final double AMBIENT = 293.15;
    public static final PropulsionState COLD = new PropulsionState(0.0, AMBIENT, 0.0, 0.0, 43.0e6, AMBIENT, 0.0);

    public PropulsionState {
        water = finite(water, 0.0);
        boilerK = finite(boilerK, AMBIENT);
        burnJ = finite(burnJ, 0.0);
        tankKg = finite(tankKg, 0.0);
        tankLhv = tankLhv > 0.0 ? tankLhv : 43.0e6;
        engineK = finite(engineK, AMBIENT);
        spool = Math.clamp(finite(spool, 0.0), 0.0, 1.0);
    }

    private static double finite(double v, double otherwise) {
        return Double.isFinite(v) ? Math.max(0.0, v) : otherwise;
    }

    public PropulsionState withWater(double w) {
        return new PropulsionState(w, boilerK, burnJ, tankKg, tankLhv, engineK, spool);
    }

    public PropulsionState withBurn(double j) {
        return new PropulsionState(water, boilerK, j, tankKg, tankLhv, engineK, spool);
    }

    public PropulsionState withTank(double kg, double lhv) {
        return new PropulsionState(water, boilerK, burnJ, kg, lhv, engineK, spool);
    }
}

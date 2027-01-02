package com.mechanica.backpack.propulsion;

/**
 * Ventoinhas eletricas: cada newton custa {@link #WATTS_PER_NEWTON} W das baterias, na hora. Sem energia, nao ha forca. O
 * empuxo fica limitado pelo que as baterias fornecem: uma avancada (1 kW) so freia a queda; pairar com 130 kg pede ~3,8 kW.
 */
public final class ElectricFans {
    private ElectricFans() {}

    public static final double WATTS_PER_NEWTON = 3.0;

    /** Empuxo que a potencia e a energia deixam por este passo (N). */
    public static double available(double maxThrust, double watts, double joules, double dt) {
        double byPower = Math.max(0.0, watts) / WATTS_PER_NEWTON;
        double byEnergy = dt <= 0.0 ? byPower : Math.max(0.0, joules) / (WATTS_PER_NEWTON * dt);
        return Math.min(maxThrust, Math.min(byPower, byEnergy));
    }

    public static double watts(double thrust) {
        return thrust * WATTS_PER_NEWTON;
    }
}

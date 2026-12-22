package com.mechanica.physics.propulsion;

/**
 * Tracao de uma roda ou esteira.
 *
 * @param radiusMeters raio de rolagem
 * @param rollingResistance fracao do peso que resiste ao rolamento (0,01 trilho; 0,05 pneu em terra)
 */
public record WheelTraction(double radiusMeters, double rollingResistance) {
    /** Escorregamento em que a roda ja usa ~70 % da aderencia (m/s). */
    private static final double SLIP_SPEED = 0.3;
    /** Velocidade abaixo da qual a resistencia some aos poucos, para o veiculo parar sem tremer (m/s). */
    private static final double ROLL_SPEED = 0.1;

    public WheelTraction {
        if (!(radiusMeters > 0.0) || !Double.isFinite(radiusMeters) || !(rollingResistance >= 0.0 && rollingResistance < 1.0)) {
            throw new IllegalArgumentException("Roda invalida: " + radiusMeters + ", " + rollingResistance);
        }
    }

    /**
     * @param driveNewtons forca da roda no veiculo, no sentido do avanco
     * @param rollingNewtons resistencia ao rolamento, ja com sinal contrario ao avanco
     * @param wheelTorqueNm torque que o chao opoe a roda
     * @param slipMetersPerSecond velocidade da borda menos a do veiculo
     */
    public record Contact(double driveNewtons, double rollingNewtons, double wheelTorqueNm, double slipMetersPerSecond) {}

    /** @param grip coeficiente de atrito entre roda e chao @param loadNewtons peso sobre a roda (0 = no ar) */
    public Contact at(double omega, double speed, double loadNewtons, double grip) {
        if (!Double.isFinite(omega + speed) || !(loadNewtons >= 0.0) || !Double.isFinite(loadNewtons) || !(grip >= 0.0)) {
            throw new IllegalArgumentException("Condicao de roda invalida");
        }
        double slip = omega * radiusMeters - speed;
        double drive = grip * loadNewtons * slip / Math.sqrt(slip * slip + SLIP_SPEED * SLIP_SPEED);
        double rolling = -rollingResistance * loadNewtons * speed / Math.sqrt(speed * speed + ROLL_SPEED * ROLL_SPEED);
        return new Contact(drive, rolling, drive * radiusMeters, slip);
    }
}

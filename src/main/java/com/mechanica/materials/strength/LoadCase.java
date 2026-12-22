package com.mechanica.materials.strength;

/**
 * Carga aplicada a um membro estrutural. Sinais sao ignorados (usa-se o modulo): nao ha modelo de
 * flambagem nem de flexao nesta versao.
 *
 * @param axialForceNewtons forca axial externa (N)
 * @param torqueNewtonMeters torque transmitido (N·m)
 * @param supportedMassKg massa suportada axialmente; vira forca m·g (kg)
 * @param temperatureKelvin temperatura de operacao do membro (K, > 0)
 */
public record LoadCase(double axialForceNewtons, double torqueNewtonMeters, double supportedMassKg, double temperatureKelvin) {
    public LoadCase {
        if (!Double.isFinite(axialForceNewtons) || !Double.isFinite(torqueNewtonMeters)) {
            throw new IllegalArgumentException("Forca e torque devem ser finitos");
        }
        if (!Double.isFinite(supportedMassKg) || supportedMassKg < 0.0) {
            throw new IllegalArgumentException("Massa suportada invalida: " + supportedMassKg);
        }
        if (!Double.isFinite(temperatureKelvin) || temperatureKelvin <= 0.0) {
            throw new IllegalArgumentException("Temperatura (K) deve ser > 0: " + temperatureKelvin);
        }
    }
}

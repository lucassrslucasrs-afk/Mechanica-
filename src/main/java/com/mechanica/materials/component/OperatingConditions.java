package com.mechanica.materials.component;

/**
 * Condicoes de operacao de um componente em um passo de simulacao.
 *
 * @param axialForceNewtons forca axial externa (N)
 * @param torqueNewtonMeters torque transmitido (N·m)
 * @param supportedMassKg massa suportada (kg, >= 0)
 * @param temperatureKelvin temperatura do componente (K, > 0)
 * @param activityRatio atividade em relacao ao nominal (>= 0): velocidade, vazao, ciclo de trabalho
 * @param cyclesPerSecond frequencia de ciclos de carga (>= 0); em rotacao, rpm/60
 * @param lubrication 1 = totalmente lubrificado ... 0 = a seco
 */
public record OperatingConditions(
        double axialForceNewtons,
        double torqueNewtonMeters,
        double supportedMassKg,
        double temperatureKelvin,
        double activityRatio,
        double cyclesPerSecond,
        double lubrication) {

    public OperatingConditions {
        if (!Double.isFinite(axialForceNewtons) || !Double.isFinite(torqueNewtonMeters)) {
            throw new IllegalArgumentException("Forca e torque devem ser finitos");
        }
        if (!(supportedMassKg >= 0.0) || !Double.isFinite(supportedMassKg)) {
            throw new IllegalArgumentException("supportedMassKg invalido: " + supportedMassKg);
        }
        if (!(temperatureKelvin > 0.0) || !Double.isFinite(temperatureKelvin)) {
            throw new IllegalArgumentException("temperatureKelvin invalido: " + temperatureKelvin);
        }
        if (!(activityRatio >= 0.0) || !Double.isFinite(activityRatio)) {
            throw new IllegalArgumentException("activityRatio invalido: " + activityRatio);
        }
        if (!(cyclesPerSecond >= 0.0) || !Double.isFinite(cyclesPerSecond)) {
            throw new IllegalArgumentException("cyclesPerSecond invalido: " + cyclesPerSecond);
        }
        if (!(lubrication >= 0.0 && lubrication <= 1.0)) {
            throw new IllegalArgumentException("lubrication fora de [0,1]: " + lubrication);
        }
    }
}

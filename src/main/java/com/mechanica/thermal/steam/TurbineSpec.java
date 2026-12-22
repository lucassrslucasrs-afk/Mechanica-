package com.mechanica.thermal.steam;

import com.mechanica.physics.power.TorqueSource;
import com.mechanica.physics.rotation.Rotation;

/**
 * Turbina a vapor.
 *
 * @param flowCoefficient K em {@code m = K sqrt(p1² - p2²) / sqrt(T1)} (lei de Stodola)
 * @param torque curva de torque; o rendimento e maximo na metade da velocidade a vazio
 * @param maxRpm rotacao em que a protecao fecha o vapor
 */
public record TurbineSpec(double flowCoefficient, TorqueSource torque, double maxRpm) {
    public TurbineSpec {
        SteamMath.requirePositive(flowCoefficient, "flowCoefficient");
        SteamMath.requirePositive(maxRpm, "maxRpm");
        if (torque == null) {
            throw new IllegalArgumentException("torque obrigatorio");
        }
    }

    /**
     * Turbina projetada para uma condicao nominal: vapor saturado a {@code inletPa}, escape a {@code outletPa}.
     *
     * @param efficiency rendimento maximo em relacao a expansao ideal, em (0, 1)
     * @param ratedRpm rotacao de melhor rendimento
     */
    public static TurbineSpec rated(double inletPa, double outletPa, double massFlowKgPerS, double efficiency,
                                    double ratedRpm, double maxRpm) {
        SteamMath.requirePositive(outletPa, "outletPa");
        SteamMath.requirePositive(massFlowKgPerS, "massFlowKgPerS");
        if (!(inletPa > outletPa) || !(maxRpm > ratedRpm)) {
            throw new IllegalArgumentException("Exigido inletPa > outletPa e maxRpm > ratedRpm");
        }
        double inletKelvin = SteamMath.saturationTemperature(inletPa);
        double power = massFlowKgPerS * SteamMath.isentropicDrop(inletPa, inletKelvin, outletPa);
        double omega = Rotation.rpmToRadPerSecond(ratedRpm);
        double ratedTorque = efficiency * power / omega;
        return new TurbineSpec(massFlowKgPerS * Math.sqrt(inletKelvin) / Math.sqrt(inletPa * inletPa - outletPa * outletPa),
                new TorqueSource(2.0 * ratedTorque, 2.0 * omega, ratedTorque, efficiency, power), maxRpm);
    }
}

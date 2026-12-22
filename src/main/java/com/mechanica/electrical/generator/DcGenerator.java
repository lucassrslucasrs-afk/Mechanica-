package com.mechanica.electrical.generator;

import com.mechanica.physics.electrical.SourceModel;
import com.mechanica.physics.power.LoadProfile;
import com.mechanica.physics.rotation.Rotation;
import java.util.Optional;

/**
 * Gerador de corrente continua (mecanica -> eletrica). Fisica:
 * <pre>
 * E = k·|omega|                 forca eletromotriz proporcional a velocidade
 * T_eixo = k·I + T_c + b·|omega|   torque que o gerador opoe ao eixo (conjugado eletrico + atrito)
 * P_mec  = E·I + (T_c + b·|omega|)·|omega|   (potencia eletrica interna + atrito)
 * </pre>
 * Nao existe saida sem rotacao: com omega = 0 a EMF e nula.
 *
 * @param emfConstant k, em V·s/rad (> 0); tambem e a constante de torque em N·m/A
 * @param armatureResistanceOhms resistencia da armadura (ohm, >= 0)
 * @param coulombFrictionNm atrito seco do eixo (N·m, >= 0)
 * @param viscousFrictionNmSPerRad atrito viscoso (N·m·s/rad, >= 0)
 * @param ratedCurrentAmperes corrente nominal da armadura (A, > 0); acima disso ha sobrecarga
 * @param maxRpm velocidade maxima segura (RPM, > 0)
 */
public record DcGenerator(double emfConstant, double armatureResistanceOhms, double coulombFrictionNm,
                          double viscousFrictionNmSPerRad, double ratedCurrentAmperes, double maxRpm) {
    private static final double MIN_OMEGA = 1.0e-9;

    public DcGenerator {
        requirePositive(emfConstant, "emfConstant");
        requireNonNegative(armatureResistanceOhms, "armatureResistanceOhms");
        requireNonNegative(coulombFrictionNm, "coulombFrictionNm");
        requireNonNegative(viscousFrictionNmSPerRad, "viscousFrictionNmSPerRad");
        requirePositive(ratedCurrentAmperes, "ratedCurrentAmperes");
        requirePositive(maxRpm, "maxRpm");
    }

    private static void requirePositive(double v, String name) {
        if (!(v > 0.0) || !Double.isFinite(v)) {
            throw new IllegalArgumentException(name + " deve ser > 0 e finito: " + v);
        }
    }

    private static void requireNonNegative(double v, String name) {
        if (!(v >= 0.0) || !Double.isFinite(v)) {
            throw new IllegalArgumentException(name + " deve ser >= 0 e finito: " + v);
        }
    }

    public double emf(double omega) {
        return emfConstant * Math.abs(omega);
    }

    /** Fonte eletrica equivalente na velocidade dada; vazio se o eixo esta (praticamente) parado. */
    public Optional<SourceModel> sourceModel(double omega) {
        double e = emf(omega);
        return e < MIN_OMEGA ? Optional.empty() : Optional.of(new SourceModel(e, armatureResistanceOhms));
    }

    /** Torque (N·m, modulo) que o gerador opoe ao eixo: k·I + atrito. */
    public double shaftTorque(double omega, double currentAmperes) {
        return emfConstant * Math.abs(currentAmperes) + frictionTorque(omega);
    }

    public double frictionTorque(double omega) {
        double w = Math.abs(omega);
        return (w < MIN_OMEGA ? coulombFrictionNm : coulombFrictionNm + viscousFrictionNmSPerRad * w);
    }

    /**
     * Carga mecanica equivalente para circuitos de resistencia total {@code seriesResistanceOhms} (armadura +
     * linha + carga resistiva): atrito + amortecimento eletrico viscoso k²/R, compativel com a rede mecanica.
     */
    public LoadProfile equivalentMechanicalLoad(double seriesResistanceOhms) {
        if (!(seriesResistanceOhms > 0.0) || !Double.isFinite(seriesResistanceOhms)) {
            throw new IllegalArgumentException("Resistencia serie deve ser > 0: " + seriesResistanceOhms);
        }
        return new LoadProfile(coulombFrictionNm,
                viscousFrictionNmSPerRad + emfConstant * emfConstant / seriesResistanceOhms, 0.0);
    }

    public double maxOmega() {
        return Rotation.rpmToRadPerSecond(maxRpm);
    }

    public GeneratorStatus status(double omega, double currentAmperes) {
        if (Math.abs(omega) < MIN_OMEGA) {
            return GeneratorStatus.IDLE;
        }
        if (Math.abs(omega) > maxOmega()) {
            return GeneratorStatus.OVERSPEED;
        }
        if (Math.abs(currentAmperes) > ratedCurrentAmperes) {
            return GeneratorStatus.OVERLOAD;
        }
        return GeneratorStatus.RUNNING;
    }
}

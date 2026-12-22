package com.mechanica.materials.strength;

import com.mechanica.materials.PhysicalProperties;
import com.mechanica.physics.Constants;
import java.util.ArrayList;
import java.util.List;

/**
 * Calculos de resistencia (Modulo 09). Deterministico: nenhuma falha aleatoria.
 *
 * <p>Modelo (simplificado e documentado em docs/modulo-09-resistencia.md):
 * <ul>
 *   <li>axial: sigma = F / A, com F = F_ext + m·g;</li>
 *   <li>torcao (secao circular macica): tau = T / (pi r³ / 2);</li>
 *   <li>combinacao (von Mises): sigma_eq = sqrt(sigma² + 3 tau²); flexao e flambagem NAO modeladas;</li>
 *   <li>resistencia efetiva = limite de tracao x {@link #temperatureDerating}; FS = efetiva / sigma_eq;</li>
 *   <li>fadiga: limite de resistencia a fadiga Se = 0,5 x efetiva; N = 1e6·(Se/sigma)^8 ciclos; regra de Miner.</li>
 * </ul>
 * Os coeficientes de derating, o expoente 8 e os limiares de FS sao aproximacoes de gameplay.
 */
public final class StrengthCalculator {
    /** FS minimo para NOMINAL. */
    public static final double NOMINAL_MIN_SF = 2.0;
    /** FS minimo para CAUTION. */
    public static final double CAUTION_MIN_SF = 1.5;
    /** FS minimo para CRITICAL; abaixo disso, FAILURE. */
    public static final double CRITICAL_MIN_SF = 1.0;
    /** Fracao da resistencia efetiva que define o limite de fadiga. */
    public static final double ENDURANCE_RATIO = 0.5;
    /** Vida de referencia, em ciclos, na tensao igual ao limite de fadiga. */
    public static final double REFERENCE_CYCLES = 1.0e6;
    /** Inclinacao da curva S-N (gameplay). */
    public static final double SN_EXPONENT = 8.0;
    /** Dano de fadiga a partir do qual ha alerta / estado critico. */
    public static final double FATIGUE_CAUTION = 0.5;
    public static final double FATIGUE_CRITICAL = 0.8;

    private StrengthCalculator() {}

    /**
     * Derating termico em [0, 1], em funcao de T e da temperatura maxima operacional Tmax (K):
     * 1 ate 0,5 Tmax; cai linearmente a 0,5 em Tmax; cai a 0 em 1,25 Tmax (gameplay).
     */
    public static double temperatureDerating(double temperatureKelvin, double maxOperatingKelvin) {
        double lo = 0.5 * maxOperatingKelvin;
        double hi = 1.25 * maxOperatingKelvin;
        if (temperatureKelvin <= lo) {
            return 1.0;
        }
        if (temperatureKelvin <= maxOperatingKelvin) {
            return 1.0 - 0.5 * (temperatureKelvin - lo) / (maxOperatingKelvin - lo);
        }
        if (temperatureKelvin < hi) {
            return 0.5 * (hi - temperatureKelvin) / (hi - maxOperatingKelvin);
        }
        return 0.0;
    }

    /** Tensao equivalente de von Mises (Pa) para carga axial e de torcao. */
    public static double equivalentStressPa(double axialForceNewtons, double torqueNewtonMeters, CircularSection s) {
        double sigma = Math.abs(axialForceNewtons) / s.areaSquareMeters();
        double tau = Math.abs(torqueNewtonMeters) / s.torsionSectionModulusCubicMeters();
        return Math.sqrt(sigma * sigma + 3.0 * tau * tau);
    }

    /** Numero de ciclos de carga de uma rotacao: rpm/60 x segundos. */
    public static double cyclesFromRotation(double rpm, double seconds) {
        return Math.abs(rpm) / 60.0 * seconds;
    }

    /**
     * Dano de fadiga (regra de Miner) de {@code cycles} ciclos a tensao {@code stressPa}, dado o limite
     * efetivo do material. Zero se a tensao nao excede o limite de fadiga.
     */
    public static double fatigueDamage(double stressPa, double cycles, double effectiveStrengthPa) {
        if (!(cycles > 0.0) || !(stressPa > 0.0)) {
            return 0.0;
        }
        double endurance = ENDURANCE_RATIO * effectiveStrengthPa;
        if (stressPa <= endurance) {
            return 0.0;
        }
        double life = REFERENCE_CYCLES * Math.pow(endurance / stressPa, SN_EXPONENT);
        return life <= 0.0 ? Double.POSITIVE_INFINITY : cycles / life;
    }

    public static StructuralAssessment assess(StructuralMember member, LoadCase load, double accumulatedFatigueDamage) {
        if (!Double.isFinite(accumulatedFatigueDamage) || accumulatedFatigueDamage < 0.0) {
            throw new IllegalArgumentException("Dano de fadiga acumulado invalido: " + accumulatedFatigueDamage);
        }
        PhysicalProperties mat = member.material();
        double axial = load.axialForceNewtons() + load.supportedMassKg() * Constants.STANDARD_GRAVITY;
        double sigmaEq = equivalentStressPa(axial, load.torqueNewtonMeters(), member.section());
        double derating = temperatureDerating(load.temperatureKelvin(), mat.maxOperatingTemperature());
        double limit = mat.tensileStrength() * 1.0e6 * derating;

        double sf;
        if (derating == 0.0) {
            sf = 0.0;
        } else if (sigmaEq == 0.0) {
            sf = Double.POSITIVE_INFINITY;
        } else {
            sf = limit / sigmaEq;
        }

        StructuralStatus status = statusForSafetyFactor(sf);
        List<StructuralWarning> warnings = new ArrayList<>();
        if (sf < NOMINAL_MIN_SF) {
            warnings.add(StructuralWarning.OVERSTRESS);
        }
        if (load.temperatureKelvin() > mat.maxOperatingTemperature()) {
            warnings.add(StructuralWarning.OVERTEMPERATURE);
            status = StructuralStatus.worst(status, StructuralStatus.CRITICAL);
        }
        if (accumulatedFatigueDamage >= FATIGUE_CAUTION) {
            warnings.add(StructuralWarning.FATIGUE_ADVANCED);
            StructuralStatus fatigue = accumulatedFatigueDamage >= 1.0 ? StructuralStatus.FAILURE
                    : accumulatedFatigueDamage >= FATIGUE_CRITICAL ? StructuralStatus.CRITICAL : StructuralStatus.CAUTION;
            status = StructuralStatus.worst(status, fatigue);
        }
        FailureMode mode = status == StructuralStatus.FAILURE ? member.failureMode() : null;
        return new StructuralAssessment(sigmaEq, limit, sf, derating, accumulatedFatigueDamage, status, warnings, mode);
    }

    static StructuralStatus statusForSafetyFactor(double sf) {
        if (sf >= NOMINAL_MIN_SF) {
            return StructuralStatus.NOMINAL;
        }
        if (sf >= CAUTION_MIN_SF) {
            return StructuralStatus.CAUTION;
        }
        if (sf >= CRITICAL_MIN_SF) {
            return StructuralStatus.CRITICAL;
        }
        return StructuralStatus.FAILURE;
    }
}

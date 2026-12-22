package com.mechanica.materials.strength;

import java.util.List;

/**
 * Resultado da avaliacao de um membro sob carga.
 *
 * @param equivalentStressPa tensao equivalente de von Mises (Pa)
 * @param limitStressPa resistencia efetiva = tracao do material x derating termico (Pa)
 * @param safetyFactor limitStressPa / equivalentStressPa (infinito sem carga; 0 se a resistencia termica for nula)
 * @param temperatureDerating fator termico em [0, 1]
 * @param fatigueDamage dano de fadiga acumulado (Miner; 1 = esgotado)
 * @param status pior estado entre estatico, termico e fadiga
 * @param warnings sinais de alerta ativos
 * @param failureMode comportamento a aplicar; nao nulo somente se {@code status == FAILURE}
 */
public record StructuralAssessment(
        double equivalentStressPa,
        double limitStressPa,
        double safetyFactor,
        double temperatureDerating,
        double fatigueDamage,
        StructuralStatus status,
        List<StructuralWarning> warnings,
        FailureMode failureMode) {

    public StructuralAssessment {
        warnings = List.copyOf(warnings);
    }

    /** Margem de seguranca em %: (FS - 1) x 100; infinita sem carga. */
    public double marginPercent() {
        return (safetyFactor - 1.0) * 100.0;
    }
}

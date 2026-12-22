package com.mechanica.materials.component;

import com.mechanica.materials.strength.StructuralAssessment;
import com.mechanica.materials.wear.WearState;

/**
 * Resultado de um passo de simulacao de componente.
 *
 * @param operable falso se ha falha estrutural ou o componente esta inoperante por desgaste/fadiga
 * @param efficiency multiplicador de eficiencia/capacidade em [0, 1] devido ao desgaste (0 se nao operavel)
 */
public record ComponentStepResult(WearState newState, StructuralAssessment assessment, double efficiency, boolean operable) {}

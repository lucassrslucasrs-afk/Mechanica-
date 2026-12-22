package com.mechanica.materials.component;

import com.mechanica.materials.strength.LoadCase;
import com.mechanica.materials.strength.StrengthCalculator;
import com.mechanica.materials.strength.StructuralAssessment;
import com.mechanica.materials.strength.StructuralStatus;
import com.mechanica.materials.wear.ComponentCondition;
import com.mechanica.materials.wear.WearInputs;
import com.mechanica.materials.wear.WearModel;
import com.mechanica.materials.wear.WearState;

/**
 * Passo de simulacao de um componente: resistencia (Modulo 09) + desgaste e fadiga (Modulo 10).
 * Deterministico e sem estado proprio: recebe e devolve o {@link WearState}.
 */
public final class ComponentSimulator {
    private ComponentSimulator() {}

    /**
     * @param difficultyWearMultiplier {@code SimulationDifficulty.wearMultiplier()}, em (0, 10]
     * @param dtSeconds duracao do passo (s)
     */
    public static ComponentStepResult step(ComponentSpec spec, WearState state, OperatingConditions op,
                                           double difficultyWearMultiplier, double dtSeconds) {
        if (!Double.isFinite(dtSeconds) || dtSeconds < 0.0) {
            throw new IllegalArgumentException("dtSeconds invalido: " + dtSeconds);
        }
        // 1. resistencia com o dano de fadiga ate agora
        LoadCase load = new LoadCase(op.axialForceNewtons(), op.torqueNewtonMeters(), op.supportedMassKg(), op.temperatureKelvin());
        StructuralAssessment assessment = StrengthCalculator.assess(spec.structuralMember(), load, state.fatigueDamage());

        // 2. fadiga deste passo e razao de carga em relacao a tensao nominal
        double cycles = op.cyclesPerSecond() * dtSeconds;
        double fatigueIncrement = StrengthCalculator.fatigueDamage(assessment.equivalentStressPa(), cycles, assessment.limitStressPa());
        if (!Double.isFinite(fatigueIncrement)) {
            fatigueIncrement = 1.0; // vida zero: dano maximo (WearState satura em 1)
        }
        double loadRatio = assessment.equivalentStressPa() / spec.ratedStressPa();

        // 3. desgaste
        WearInputs inputs = new WearInputs(
                loadRatio, op.activityRatio(), op.temperatureKelvin(), spec.material().maxOperatingTemperature(),
                op.lubrication(), spec.quality(), spec.material().wearResistance(), assessment.status(),
                difficultyWearMultiplier, Math.min(fatigueIncrement, 1.0));
        WearState next = WearModel.advance(state, spec.wearProfile(), inputs, dtSeconds);

        boolean operable = assessment.status() != StructuralStatus.FAILURE
                && next.condition() != ComponentCondition.INOPERABLE;
        double efficiency = operable ? WearModel.efficiencyMultiplier(next) : 0.0;
        return new ComponentStepResult(next, assessment, efficiency, operable);
    }
}

package com.mechanica.industrial.machine;

import com.mechanica.api.sensor.Quantity;
import com.mechanica.materials.component.ComponentKind;
import java.util.Map;

/**
 * O que ha em volta da maquina neste tick.
 *
 * @param readings leituras reais das grandezas disponiveis
 * @param installed componentes instalados
 * @param wearMultiplier dificuldade ({@code SimulationDifficulty.wearMultiplier})
 */
public record MachineEnvironment(Map<Quantity, Double> readings, Map<ComponentKind, Integer> installed, double ambientKelvin,
                                 double wearMultiplier) {
    public MachineEnvironment {
        readings = Map.copyOf(readings);
        installed = Map.copyOf(installed);
        if (!(ambientKelvin > 0.0) || !Double.isFinite(ambientKelvin) || !(wearMultiplier > 0.0)) {
            throw new IllegalArgumentException("Ambiente invalido");
        }
    }

    /** Sem leituras nem componentes. */
    public static MachineEnvironment simple(double ambientKelvin, double wearMultiplier) {
        return new MachineEnvironment(Map.of(), Map.of(), ambientKelvin, wearMultiplier);
    }
}

package com.mechanica.industrial.machine;

import com.mechanica.api.machine.MachineTotals;
import com.mechanica.data.DataCorruptionException;
import com.mechanica.data.validation.Validate;
import com.mechanica.materials.wear.WearState;

/**
 * Estado salvo de uma maquina.
 *
 * @param on chave ligada
 * @param throttle ritmo pedido, de 0 a 1
 * @param kelvin temperatura do corpo
 * @param tripped parada por calor, esperando esfriar
 * @param job trabalho em andamento, ou vazio
 * @param progressJoules energia ja gasta nele
 * @param totals contadores
 */
public record MachineStatus(boolean on, double throttle, double kelvin, boolean tripped, String job, double progressJoules, WearState wear,
                            MachineTotals totals) {
    private static final double MAX_KELVIN = 1.0e5;
    private static final double MAX_JOULES = 1.0e15;

    public MachineStatus {
        if (!(throttle >= 0.0 && throttle <= 1.0) || !(kelvin > 0.0 && kelvin <= MAX_KELVIN) || job == null
                || !(progressJoules >= 0.0 && progressJoules <= MAX_JOULES) || wear == null || totals == null) {
            throw new IllegalArgumentException("Estado de maquina invalido");
        }
    }

    /** Com os contadores zerados. */
    public MachineStatus(boolean on, double throttle, double kelvin, boolean tripped, String job, double progressJoules, WearState wear) {
        this(on, throttle, kelvin, tripped, job, progressJoules, wear, MachineTotals.ZERO);
    }

    public MachineStatus withTotals(MachineTotals t) {
        return new MachineStatus(on, throttle, kelvin, tripped, job, progressJoules, wear, t);
    }

    public static MachineStatus fresh(double ambientKelvin) {
        return new MachineStatus(true, 1.0, ambientKelvin, false, "", 0.0, WearState.NEW_COMPONENT);
    }

    /** Dados lidos do disco. */
    public static MachineStatus fromStored(boolean on, double throttle, double kelvin, boolean tripped, String job, double progress,
                                           WearState wear) throws DataCorruptionException {
        Validate.inRange(throttle, 0.0, 1.0, "throttle");
        Validate.inRange(kelvin, 1.0e-6, MAX_KELVIN, "kelvin");
        Validate.inRange(progress, 0.0, MAX_JOULES, "progress");
        return new MachineStatus(on, throttle, kelvin, tripped, job, progress, wear);
    }
}

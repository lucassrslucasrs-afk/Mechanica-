package com.mechanica.automation.sensor;

import com.mechanica.api.machine.MachineState;
import com.mechanica.api.sensor.Quantity;
import com.mechanica.data.DataCorruptionException;
import com.mechanica.data.validation.Validate;

/**
 * Ajuste de um sensor.
 *
 * @param reference no modo proporcional, a leitura que da sinal 15; nos demais, o limite. Na unidade padrao da grandeza
 */
public record SensorSettings(Quantity quantity, Mode mode, double reference) {
    public enum Mode {
        /** Sinal de 0 a 15 conforme a leitura. */
        PROPORTIONAL,
        /** 15 enquanto a leitura esta no limite ou acima. */
        ABOVE,
        /** 15 enquanto esta abaixo do limite. */
        BELOW;

        public Mode next() {
            return values()[(ordinal() + 1) % values().length];
        }
    }

    /** Sinal maximo de redstone. */
    public static final int MAX_SIGNAL = 15;
    /** Folga para voltar atras, em relacao ao limite: sem ela o sinal piscaria com a leitura em cima da linha. */
    static final double HYSTERESIS = 0.02;
    private static final double CELSIUS_ZERO = 273.15;
    private static final double MAX_REFERENCE = 1.0e12;

    public SensorSettings {
        if (quantity == null || mode == null || !(reference > 0.0 && reference <= MAX_REFERENCE)) {
            throw new IllegalArgumentException("Ajuste de sensor invalido: " + quantity + ", " + mode + ", " + reference);
        }
    }

    /** Ajuste de fabrica de cada grandeza. */
    public static SensorSettings defaults(Quantity q) {
        double reference = switch (q) {
            case ROTATION_SPEED -> 300.0;
            case TORQUE -> 1_000.0;
            case POWER -> 15_000.0;
            case ENERGY -> 1.0e6;
            case TEMPERATURE -> 500.0 + CELSIUS_ZERO;
            case PRESSURE -> 1.0e6;
            case VOLTAGE -> 240.0;
            case CURRENT -> 100.0;
            case FLUID_FLOW -> 0.1;
            case FILL_FRACTION, POSITION -> 1.0;
            case ITEM_COUNT -> 64.0;
            case MACHINE_STATE -> MAX_SIGNAL; // sinal = numero do estado
        };
        return new SensorSettings(q, Mode.PROPORTIONAL, reference);
    }

    public static SensorSettings fromStored(String quantity, String mode, double reference) throws DataCorruptionException {
        Validate.inRange(reference, Double.MIN_VALUE, MAX_REFERENCE, "reference");
        for (Quantity q : Quantity.values()) {
            for (Mode m : Mode.values()) {
                if (q.name().equals(quantity) && m.name().equals(mode)) {
                    return new SensorSettings(q, m, reference);
                }
            }
        }
        throw new DataCorruptionException("Ajuste de sensor desconhecido: " + quantity + ", " + mode);
    }

    public SensorSettings withMode(Mode m) {
        return new SensorSettings(quantity, m, reference);
    }

    /** Usa a leitura atual como referencia; mantem a antiga se a leitura e zero. */
    public SensorSettings calibrated(double reading) {
        return reading > zero() && reading <= MAX_REFERENCE ? new SensorSettings(quantity, mode, reading) : this;
    }

    /** Leitura que vale sinal zero: 0 °C na temperatura, senao zero mesmo. */
    private double zero() {
        return quantity == Quantity.TEMPERATURE ? CELSIUS_ZERO : 0.0;
    }

    /**
     * Sinal de redstone, de 0 a 15.
     *
     * @param reading leitura atual; {@code NaN} = nada para medir, que da sempre 0
     * @param previous sinal anterior
     */
    public int signal(double reading, int previous) {
        if (Double.isNaN(reading)) {
            return 0;
        }
        double margin = quantity == Quantity.MACHINE_STATE || quantity == Quantity.ITEM_COUNT ? 0.0 : HYSTERESIS * (reference - zero());
        return switch (mode) {
            case PROPORTIONAL -> {
                double fraction = (reading - zero()) / Math.max(reference - zero(), Double.MIN_NORMAL);
                // qualquer coisa acima de zero ja da 1, como o comparador faz com um bau
                yield fraction <= 0.0 ? 0 : (int) Math.clamp(Math.floor(MAX_SIGNAL * fraction + 1.0e-9), 1, MAX_SIGNAL);
            }
            case ABOVE -> reading >= (previous > 0 ? reference - margin : reference) ? MAX_SIGNAL : 0;
            case BELOW -> reading < (previous > 0 ? reference + margin : reference) ? MAX_SIGNAL : 0;
        };
    }

    /** Estado da maquina para exibir, ou nulo. */
    public static MachineState stateOf(Quantity q, double reading) {
        return q == Quantity.MACHINE_STATE && !Double.isNaN(reading) ? Readings.machineState(reading) : null;
    }
}

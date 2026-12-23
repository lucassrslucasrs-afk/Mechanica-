package com.mechanica.automation.actuator;

import com.mechanica.api.sensor.IActuator;
import com.mechanica.api.sensor.Quantity;
import java.util.function.DoubleConsumer;

/**
 * Atuador ligado a um comando de uma rede simulada, com o tempo de percurso de uma peca real. Serve para valvula
 * ({@code v -> rede.setOpening(tubo, v)}), bomba ({@code v -> rede.setPumpSpeed(tubo, v)}) e interruptor eletrico
 * ({@code v -> rede.setClosed(a, b, v >= 0.5)}).
 */
public final class NetworkActuator implements IActuator {
    private final Positioner drive;
    private final DoubleConsumer output;

    /** Aplica a posicao inicial na hora. */
    public NetworkActuator(Positioner drive, DoubleConsumer output) {
        this.drive = drive;
        this.output = output;
        output.accept(drive.position());
    }

    public double position() {
        return drive.position();
    }

    public void advance(double seconds) {
        if (drive.advance(seconds)) {
            output.accept(drive.position());
        }
    }

    @Override
    public Quantity controlledQuantity() {
        return Quantity.POSITION;
    }

    @Override
    public double minSetpoint() {
        return 0.0;
    }

    @Override
    public double maxSetpoint() {
        return 1.0;
    }

    @Override
    public double setSetpoint(double requested) {
        return drive.moveTo(requested);
    }
}

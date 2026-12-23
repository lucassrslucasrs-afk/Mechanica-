package com.mechanica.automation.actuator;

import com.mechanica.api.machine.IControllable;
import com.mechanica.api.sensor.IActuator;
import com.mechanica.api.sensor.Quantity;
import com.mechanica.data.DataCorruptionException;
import com.mechanica.data.validation.Validate;

/**
 * Comanda uma maquina: liga e desliga, ajusta o ritmo ou segura a rotacao. Nos dois primeiros o comando vale uma vez,
 * entao o jogador ainda pode mexer na maquina com a mao; o regulador age o tempo todo.
 */
public final class MachineDrive implements IActuator {
    public enum Mode {
        SWITCH,
        THROTTLE,
        /** Muda o ritmo para manter a rotacao pedida. */
        GOVERNOR
    }

    /** Maior rotacao que o regulador aceita (RPM). */
    public static final double MAX_RPM = 600.0;
    private static final int MAX_SIGNAL = 15;
    /** Regulador: ritmo por erro relativo, e por erro relativo por segundo. */
    private static final double PROPORTIONAL = 2.0;
    private static final double INTEGRAL = 0.5;
    /** Erro relativo tolerado: dentro dele o regulador fica quieto. */
    private static final double DEAD_BAND = 0.01;
    /** Menor mudanca que vale a pena mandar: cada uma refaz a conta da rede de eixos. */
    private static final double THROTTLE_STEP = 0.01;

    private Mode mode;
    private double setpoint;
    private boolean pending;
    /** Ritmo que segura a carga atual; negativo = regulador ainda nao comecou. */
    private double hold = -1.0;

    /** Sem comando nenhum: a maquina fica como esta. */
    public MachineDrive() {
        this(Mode.SWITCH, Double.NaN);
    }

    private MachineDrive(Mode mode, double setpoint) {
        this.mode = mode;
        this.setpoint = setpoint;
    }

    /** @param setpoint {@code NaN} se nenhum comando foi dado */
    public static MachineDrive fromStored(String mode, double setpoint) throws DataCorruptionException {
        for (Mode m : Mode.values()) {
            if (m.name().equals(mode)) {
                if (!Double.isNaN(setpoint)) {
                    Validate.inRange(setpoint, 0.0, max(m), "setpoint");
                }
                return new MachineDrive(m, setpoint);
            }
        }
        throw new DataCorruptionException("Modo de acionador desconhecido: " + mode);
    }

    public Mode mode() {
        return mode;
    }

    /** Ultimo comando; {@code NaN} se nenhum. */
    public double setpoint() {
        return setpoint;
    }

    private static double max(Mode m) {
        return m == Mode.GOVERNOR ? MAX_RPM : 1.0;
    }

    /** Passa ao proximo modo que a maquina aceita e solta o que o anterior tinha feito. */
    public void nextMode(IControllable machine) {
        release(machine);
        mode = machine.canThrottle() ? Mode.values()[(mode.ordinal() + 1) % Mode.values().length] : Mode.SWITCH;
        setpoint = Double.NaN;
        pending = false;
        hold = -1.0;
    }

    /** Devolve o ritmo cheio: sem o acionador nao ha outro jeito de mexer nele. */
    public void release(IControllable machine) {
        if (mode != Mode.SWITCH && machine.canThrottle()) {
            machine.setThrottle(1.0);
        }
    }

    /** Comando pelo redstone: no interruptor, qualquer sinal liga; nos outros, 15 e o maximo. */
    public void command(int signal) {
        setSetpoint(mode == Mode.SWITCH ? Math.signum(signal) : maxSetpoint() * signal / MAX_SIGNAL);
    }

    /** @param rpm rotacao do eixo da maquina */
    public void tick(IControllable machine, double rpm, double seconds) {
        if (Double.isNaN(setpoint)) {
            return;
        }
        if (mode == Mode.GOVERNOR) {
            govern(machine, rpm, seconds);
        } else if (pending) {
            pending = false;
            if (mode == Mode.SWITCH) {
                machine.switchOn(setpoint >= 0.5);
            } else if (machine.canThrottle()) {
                machine.setThrottle(setpoint);
            }
        }
    }

    private void govern(IControllable machine, double rpm, double seconds) {
        if (!machine.canThrottle()) {
            return;
        }
        double wanted = 0.0;
        if (setpoint > 0.0) {
            double error = (setpoint - rpm) / setpoint;
            if (hold < 0.0) {
                hold = machine.throttle();
            } else if (Math.abs(error) < DEAD_BAND) {
                return;
            }
            double raw = hold + PROPORTIONAL * error;
            // no limite, a parte acumulada para de crescer: senao o eixo passaria muito da rotacao pedida
            if ((raw < 1.0 || error < 0.0) && (raw > 0.0 || error > 0.0)) {
                hold = Math.clamp(hold + INTEGRAL * error * seconds, 0.0, 1.0);
            }
            wanted = Math.clamp(hold + PROPORTIONAL * error, 0.0, 1.0);
        }
        boolean limit = wanted == 0.0 || wanted == 1.0;
        if (Math.abs(wanted - machine.throttle()) >= THROTTLE_STEP || (limit && wanted != machine.throttle())) {
            machine.setThrottle(wanted);
        }
    }

    // ---------- IActuator ----------

    @Override
    public Quantity controlledQuantity() {
        return mode == Mode.GOVERNOR ? Quantity.ROTATION_SPEED : Quantity.POSITION;
    }

    @Override
    public double minSetpoint() {
        return 0.0;
    }

    @Override
    public double maxSetpoint() {
        return max(mode);
    }

    @Override
    public double setSetpoint(double requested) {
        if (!Double.isFinite(requested)) {
            throw new IllegalArgumentException("Comando invalido: " + requested);
        }
        setpoint = Math.clamp(requested, 0.0, maxSetpoint());
        pending = true;
        return setpoint;
    }
}

package com.mechanica.industrial.electric;

import com.mechanica.industrial.combustion.CapacityClass;
import com.mechanica.physics.power.TorqueSource;

/**
 * O que um motor eletrico montado entrega, a partir das pecas. Cada bobina soma potencia e cada bloco de rotor aguenta um
 * torque; vale o menor. Com inversor o giro e escolhido (de 25% a 100%) e o torque fica o mesmo, entao a potencia cai junto
 * com o giro, como num motor de verdade. O acoplamento reduz o giro ate o dos eixos do mundo sem mudar a potencia.
 */
public final class MotorPerformance {
    /** Giro dos eixos do mundo que o motor busca, a 100% (rad/s), como os outros motores eletricos. */
    public static final double TARGET_OMEGA = 29.0;
    /** Potencia no eixo de cada bobina (W). */
    static final double COIL_WATTS = 6_000.0;
    /** Torque que cada bloco de rotor aguenta, no rotor (N·m). */
    static final double ROTOR_TORQUE = 120.0;
    public static final double RATED_RPM = 1800.0;
    /** Acima disso a partida direta derruba a rede: precisa de partida suave. */
    public static final double STARTER_ABOVE_WATTS = 30_000.0;
    public static final double MIN_SPEED = 0.25;
    private static final double INVERTER_BONUS = 0.03;
    /** Isolamento classe F: 155 graus nas bobinas. */
    public static final double MAX_KELVIN = 428.15;
    public static final double AIR_KELVIN = 293.15;
    private static final double BASE_CONDUCTANCE = 20.0;
    private static final double PER_STATOR_CONDUCTANCE = 10.0;
    private static final double PER_CASING_CONDUCTANCE = 15.0;
    /** O que cada ventilador tira, por grau acima do ar (W/K). */
    static final double FAN_CONDUCTANCE = 500.0;
    private static final double HEAT_CAPACITY_PER_KG = 450.0;

    private MotorPerformance() {}

    static double ratedOmega() {
        return RATED_RPM * 2.0 * Math.PI / 60.0;
    }

    /** Potencia no eixo a 100% (W): a das bobinas, ate o que o rotor aguenta. */
    public static double ratedWatts(int rotors, int coils) {
        return Math.min(coils * COIL_WATTS, rotors * ROTOR_TORQUE * ratedOmega());
    }

    public static double ratedWatts(MotorLayout l) {
        return ratedWatts(l.count(MotorPart.ROTOR), l.coils());
    }

    /** Giro escolhido, dentro do que o motor aceita: sem inversor e sempre 100%. */
    public static double speed(MotorLayout l, double asked) {
        return l.hasInverter() ? Math.clamp(asked, MIN_SPEED, 1.0) : 1.0;
    }

    /** Potencia no eixo nesse giro (W): torque constante, potencia proporcional ao giro. */
    public static double watts(MotorLayout l, double speed) {
        return ratedWatts(l) * speed(l, speed);
    }

    /** Torque nominal no rotor (N·m). */
    public static double rotorTorque(MotorLayout l) {
        return ratedWatts(l) / ratedOmega();
    }

    public static double rpm(MotorLayout l, double speed) {
        return RATED_RPM * speed(l, speed);
    }

    public static double efficiency(MotorLayout l) {
        return l.kind().efficiency() + (l.hasInverter() ? INVERTER_BONUS : 0.0);
    }

    /** Potencia eletrica a plena carga nesse giro (W). */
    public static double inputWatts(MotorLayout l, double speed) {
        return watts(l, speed) / efficiency(l);
    }

    /** Giro dos eixos do mundo que o motor busca (rad/s). */
    public static double targetOmega(MotorLayout l, double speed) {
        return TARGET_OMEGA * speed(l, speed);
    }

    /**
     * A fonte de torque de uma das saidas, nos eixos do mundo: a forca se divide igual entre o controlador e as saidas.
     *
     * @param shares quantas saidas ao todo (o controlador conta)
     */
    public static TorqueSource torque(MotorLayout l, double speed, int shares) {
        double input = Math.max(1.0, inputWatts(l, speed) / shares);
        double rated = Math.max(1.0, watts(l, speed) / shares / (0.5 * TARGET_OMEGA));
        return new TorqueSource(2.0 * rated, 2.0 * TARGET_OMEGA, rated, efficiency(l), input);
    }

    public static int shares(MotorLayout l) {
        return 1 + l.outputs().size();
    }

    public static CapacityClass capacity(MotorLayout l) {
        return CapacityClass.of(ratedWatts(l), l.stators());
    }

    /** Condutancia das bobinas para o ar (W/K). */
    public static double conductance(MotorLayout l) {
        return BASE_CONDUCTANCE + PER_STATOR_CONDUCTANCE * l.stators() + PER_CASING_CONDUCTANCE * l.count(MotorPart.CASING) + FAN_CONDUCTANCE * l.count(MotorPart.FAN);
    }

    public static double heatCapacity(MotorLayout l) {
        return HEAT_CAPACITY_PER_KG * Math.max(100.0, massKg(l));
    }

    /** Perda em calor a plena carga, a 100% (W). */
    public static double fullLoadLoss(MotorLayout l) {
        return inputWatts(l, 1.0) * (1.0 - efficiency(l));
    }

    /** Ventiladores que faltam para nao passar do limite a plena carga, com o ar a 20 graus. */
    public static int fansShort(MotorLayout l) {
        double needed = fullLoadLoss(l) / (MAX_KELVIN - AIR_KELVIN) - (conductance(l) - FAN_CONDUCTANCE * l.count(MotorPart.FAN));
        return Math.max(0, (int) Math.ceil(needed / FAN_CONDUCTANCE) - l.count(MotorPart.FAN));
    }

    public static double inertia(MotorLayout l) {
        return 8.0 + 5.0 * l.count(MotorPart.ROTOR);
    }

    public static double massKg(MotorLayout l) {
        return l.parts().entrySet().stream().mapToDouble(e -> e.getKey().massKg() * e.getValue()).sum();
    }
}

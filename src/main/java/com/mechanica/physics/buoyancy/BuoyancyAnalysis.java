package com.mechanica.physics.buoyancy;

import com.mechanica.physics.Constants;
import com.mechanica.physics.aero.FlightAxes;
import com.mechanica.physics.body.MassProperties;
import java.util.OptionalDouble;
import org.joml.Quaterniond;
import org.joml.Vector3d;
import org.joml.Vector3dc;

/**
 * Equilibrio de um dirigivel parado, para um painel mostrar antes da decolagem.
 *
 * @param spareLiftKg carga que ainda da para levar; negativo = nao sai do chao
 * @param trimPitchRad inclinacao em que ele fica parado; positiva = nariz para cima
 * @param pitchStiffness momento restaurador por radiano (N·m/rad); positivo = volta sozinho
 * @param rollStiffness idem, para os lados
 * @param pitchPeriodSeconds tempo de um balanco completo; infinito se instavel
 */
public record BuoyancyAnalysis(double spareLiftKg, double trimPitchRad, double pitchStiffness, double rollStiffness,
                               double pitchPeriodSeconds) {
    private static final double DEVIATION = Math.toRadians(1);
    private static final double MAX_ALTITUDE = 20_000.0;
    private static final int ITERATIONS = 40;

    public boolean stable() {
        return pitchStiffness > 0.0 && rollStiffness > 0.0;
    }

    public static BuoyancyAnalysis of(Aerostat ship, Atmosphere air, FlightAxes axes) {
        Vector3d right = axes.right();
        double level = torque(ship, air, axes.up(), right, 0.0);
        double pitch = stiffness(ship, air, axes.up(), right);
        double roll = stiffness(ship, air, axes.up(), axes.forward());
        MassProperties mass = ship.massWithContents(air);
        double inertia = mass.inertia().transform(right, new Vector3d()).dot(right);
        return new BuoyancyAnalysis(spareLift(ship, air), Math.atan2(level, pitch), pitch, roll,
                pitch > 0.0 ? 2.0 * Math.PI * Math.sqrt(inertia / pitch) : Double.POSITIVE_INFINITY);
    }

    /**
     * Altitude (m acima do mar) em que a sustentacao acaba, com o gas e a temperatura atuais; vazio se nem sai do chao.
     * A subida perde gas pela valvula, entao depois de descer o teto continua o mesmo.
     */
    public static OptionalDouble ceiling(Aerostat ship, double densityFactor) {
        if (spareLift(ship, Atmosphere.still(0.0, densityFactor)) < 0.0) {
            return OptionalDouble.empty();
        }
        double low = 0.0;
        double high = MAX_ALTITUDE;
        for (int i = 0; i < ITERATIONS; i++) {
            double middle = 0.5 * (low + high);
            if (spareLift(ship, Atmosphere.still(middle, densityFactor)) >= 0.0) {
                low = middle;
            } else {
                high = middle;
            }
        }
        return OptionalDouble.of(low);
    }

    private static double spareLift(Aerostat ship, Atmosphere air) {
        double lift = 0.0;
        for (GasCell c : ship.cells()) {
            // acima da altitude de enchimento o excesso ja saiu
            double kept = Math.min(c.massKg(), c.capacityKg(air, c.kelvin()));
            lift += air.density() * c.gasVolume(air) - kept;
        }
        return lift - ship.dryMass().massKg();
    }

    private static double stiffness(Aerostat ship, Atmosphere air, Vector3dc up, Vector3dc axis) {
        return -(torque(ship, air, up, axis, DEVIATION) - torque(ship, air, up, axis, -DEVIATION)) / (2.0 * DEVIATION);
    }

    /** Momento do gas em torno do centro de massa da estrutura, com o veiculo girado de {@code angle} em {@code axis}. */
    private static double torque(Aerostat ship, Atmosphere air, Vector3dc up, Vector3dc axis, double angle) {
        // girar o veiculo e o mesmo que girar o "cima" ao contrario
        Vector3d tilted = new Quaterniond().fromAxisAngleRad(axis.x(), axis.y(), axis.z(), -angle).transform(up, new Vector3d());
        Vector3d total = new Vector3d();
        for (GasCell c : ship.cells()) {
            Vector3d arm = c.space().gasCenter(tilted, c.gasVolume(air)).sub(ship.dryMass().center());
            total.fma(Constants.STANDARD_GRAVITY * c.liftKg(air), arm.cross(tilted));
        }
        return total.dot(axis);
    }
}

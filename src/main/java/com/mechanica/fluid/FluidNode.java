package com.mechanica.fluid;

import com.mechanica.physics.Constants;
import java.util.LinkedHashSet;
import java.util.Set;

/** No da rede: reservatorio, juncao ou contorno de pressao fixa. Converte massa em potencial e vice-versa. */
final class FluidNode {
    /** Abaixo deste p² (Pa²) a relacao massa-potencial do gas e linear, para nao ter derivada infinita. */
    private static final double GAS_LINEAR_BELOW = 1.0;

    final int id;
    final FluidProperties fluid;
    /** Nulo se for contorno. */
    final TankSpec tank;
    final double elevation;
    final Set<Integer> pipes = new LinkedHashSet<>();
    double mass;
    double kelvin;
    double potential;
    FluidCluster cluster;

    FluidNode(int id, FluidProperties fluid, TankSpec tank, double elevation, double kelvin) {
        this.id = id;
        this.fluid = fluid;
        this.tank = tank;
        this.elevation = elevation;
        this.kelvin = kelvin;
    }

    boolean fixed() {
        return tank == null;
    }

    private double weight() {
        return fluid.density() * Constants.STANDARD_GRAVITY;
    }

    /** Pressao na base acima da atmosferica (Pa), so para liquidos. */
    private double overAtmosphere(double phi) {
        return phi - weight() * elevation;
    }

    /** Em liquidos e relativo a atmosfera: perto do nivel zero nao se perde precisao subtraindo 1e5. */
    double potentialOf(double pressurePa) {
        return fluid.isGas() ? pressurePa * pressurePa
                : pressurePa - Constants.STANDARD_ATMOSPHERE + weight() * elevation;
    }

    double pressure() {
        if (!fluid.isGas()) {
            return Constants.STANDARD_ATMOSPHERE + overAtmosphere(potential);
        }
        return !fixed() && tank.volumeM3() > 0.0 ? mass * fluid.specificGasConstant() * kelvin / tank.volumeM3()
                : Math.sqrt(Math.max(0.0, potential));
    }

    /** Massa (kg) armazenada no potencial dado; nunca decresce com ele. */
    double massAt(double phi) {
        double v = tank.volumeM3();
        if (v == 0.0) {
            return 0.0;
        }
        if (fluid.isGas()) {
            double perPressure = v / (fluid.specificGasConstant() * kelvin);
            return perPressure * (phi >= GAS_LINEAR_BELOW ? Math.sqrt(phi) : Math.max(0.0, phi) / Math.sqrt(GAS_LINEAR_BELOW));
        }
        return fluid.density() * liquidVolume(overAtmosphere(phi));
    }

    private double liquidVolume(double over) {
        double v = tank.volumeM3();
        if (over <= 0.0) {
            return 0.0;
        }
        double k = weight() / tank.baseAreaM2();
        if (tank.vented()) {
            return Math.min(v, over / k);
        }
        // ar preso isotermico: p = p0 V/(V - x) + k x
        double b = over + Constants.STANDARD_ATMOSPHERE + k * v;
        return 2.0 * over * v / (b + Math.sqrt(b * b - 4.0 * k * over * v));
    }

    double massSlope(double phi) {
        double v = tank.volumeM3();
        if (v == 0.0) {
            return 0.0;
        }
        if (fluid.isGas()) {
            double perPressure = v / (fluid.specificGasConstant() * kelvin);
            return phi >= GAS_LINEAR_BELOW ? 0.5 * perPressure / Math.sqrt(phi)
                    : phi >= 0.0 ? perPressure / Math.sqrt(GAS_LINEAR_BELOW) : 0.0;
        }
        double over = overAtmosphere(phi);
        double k = weight() / tank.baseAreaM2();
        double x = liquidVolume(over);
        if (over < 0.0 || (tank.vented() && x >= v)) {
            return 0.0;
        }
        double air = tank.vented() ? 0.0 : Constants.STANDARD_ATMOSPHERE * v / ((v - x) * (v - x));
        return fluid.density() / (k + air);
    }

    /** Recalcula o potencial a partir da massa (apos mudanca externa). */
    void refreshPotential() {
        double v = tank.volumeM3();
        if (v == 0.0) {
            potential = potentialOf(Constants.STANDARD_ATMOSPHERE);
            return;
        }
        if (fluid.isGas()) {
            potential = potentialOf(mass * fluid.specificGasConstant() * kelvin / v);
            return;
        }
        double x = mass / fluid.density();
        double surface = tank.vented() ? Constants.STANDARD_ATMOSPHERE : Constants.STANDARD_ATMOSPHERE * v / (v - x);
        potential = potentialOf(surface + weight() * x / tank.baseAreaM2());
    }

    /** Maior massa sem passar da pressao maxima nem do volume. */
    double maxMass() {
        return massAt(potentialOf(tank.maxPressurePa()));
    }

    TankState state() {
        double p = pressure();
        double v = fixed() ? 0.0 : tank.volumeM3();
        double liquid = fluid.isGas() || v == 0.0 ? 0.0 : mass / fluid.density();
        double fill = v == 0.0 ? 0.0 : fluid.isGas() ? p / tank.maxPressurePa() : liquid / v;
        return new TankState(mass, kelvin, p, fixed() ? 0.0 : liquid / tank.baseAreaM2(), fill,
                !fixed() && p > tank.maxPressurePa() * (1.0 + 1.0e-9), fluid.withinRange(kelvin));
    }
}

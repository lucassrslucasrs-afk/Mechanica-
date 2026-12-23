package com.mechanica.electrical.generator;

import com.mechanica.electrical.ElectricalLoad;
import com.mechanica.physics.electrical.CircuitSolution;
import com.mechanica.physics.electrical.SeriesCircuit;
import com.mechanica.physics.electrical.SourceModel;
import com.mechanica.physics.power.TorqueSource;
import com.mechanica.physics.power.Transmission;
import java.util.Optional;

/**
 * Grupo gerador: fonte de torque (motor/turbina/roda) -> caixa de transmissao -> gerador CC -> linha -> carga.
 * Acopla os dominios mecanico e eletrico em regime permanente: acha a velocidade em que o torque entregue ao
 * eixo do gerador iguala o torque que o gerador opoe (que depende da corrente do circuito).
 *
 * <p>Sem potencia de entrada na fonte de torque nao ha rotacao nem saida (um gerador exige uma fonte real).
 * Com varias raizes (carga de potencia constante), escolhe a de maior velocidade (a estavel).
 */
public final class PowerPlant {
    private static final int SCAN_POINTS = 400;
    private static final int BISECTIONS = 100;

    private final TorqueSource motor;
    private final Transmission gearbox;
    private final DcGenerator generator;
    private final double lineOhms;
    private final ElectricalLoad load;

    /**
     * @param gearbox razao = omega_motor / omega_gerador (> 0) e eficiencia
     * @param lineOhms resistencia da linha entre o gerador e a carga (ohm, >= 0)
     */
    public PowerPlant(TorqueSource motor, Transmission gearbox, DcGenerator generator, double lineOhms, ElectricalLoad load) {
        if (motor == null || gearbox == null || generator == null || load == null) {
            throw new IllegalArgumentException("motor, gearbox, generator e load sao obrigatorios");
        }
        if (gearbox.ratio() <= 0.0) {
            throw new IllegalArgumentException("A razao da caixa deve ser positiva (sentido nao invertido)");
        }
        if (!(lineOhms >= 0.0) || !Double.isFinite(lineOhms)) {
            throw new IllegalArgumentException("lineOhms invalido: " + lineOhms);
        }
        this.motor = motor;
        this.gearbox = gearbox;
        this.generator = generator;
        this.lineOhms = lineOhms;
        this.load = load;
    }

    private CircuitSolution electrical(double omegaGen) {
        Optional<SourceModel> src = generator.sourceModel(omegaGen);
        if (src.isEmpty()) {
            return new CircuitSolution(0, 0, 0, 0, 0, 0, 0, true);
        }
        return load.isResistive()
                ? SeriesCircuit.solveResistive(src.get(), lineOhms, load.resistanceOhms())
                : SeriesCircuit.solveConstantPower(src.get(), lineOhms, load.powerWatts());
    }

    /** Torque entregue ao eixo do gerador menos o torque que o gerador opoe, na velocidade {@code omegaGen}. */
    private double balance(double omegaGen, double inputPowerWatts) {
        double delivered = motor.availableTorque(gearbox.ratio() * omegaGen, inputPowerWatts) * gearbox.ratio() * gearbox.efficiency();
        double current = electrical(omegaGen).currentAmperes();
        return delivered - generator.shaftTorque(omegaGen, current);
    }

    /** Resolve o regime permanente com a potencia de entrada dada a fonte de torque. */
    public PlantSolution solve(double inputPowerWatts) {
        if (!Double.isFinite(inputPowerWatts)) {
            throw new IllegalArgumentException("Potencia de entrada nao finita");
        }
        if (inputPowerWatts <= 0.0) {
            return PlantSolution.atRest(GeneratorStatus.IDLE);
        }
        if (balance(0.0, inputPowerWatts) <= 0.0) {
            return PlantSolution.atRest(GeneratorStatus.IDLE); // nao vence o atrito de partida
        }
        double wMax = motor.noLoadOmega() / gearbox.ratio();
        double lo = 0.0;
        double hi = wMax;
        if (balance(wMax, inputPowerWatts) >= 0.0) {
            lo = wMax;
        } else {
            // varredura de cima para baixo: primeira mudanca de sinal = raiz de maior velocidade (estavel)
            double upper = wMax;
            double lower = 0.0;
            for (int i = 1; i <= SCAN_POINTS; i++) {
                double w = wMax * (1.0 - (double) i / SCAN_POINTS);
                if (balance(w, inputPowerWatts) >= 0.0) {
                    lower = w;
                    break;
                }
                upper = w;
            }
            lo = lower;
            hi = upper;
            for (int k = 0; k < BISECTIONS; k++) {
                double mid = 0.5 * (lo + hi);
                if (balance(mid, inputPowerWatts) >= 0.0) {
                    lo = mid;
                } else {
                    hi = mid;
                }
            }
        }
        return assemble(lo, inputPowerWatts);
    }

    private PlantSolution assemble(double omegaGen, double inputPowerWatts) {
        double omegaMotor = gearbox.ratio() * omegaGen;
        double motorTorque = motor.availableTorque(omegaMotor, inputPowerWatts);
        double motorPower = motorTorque * omegaMotor;
        double genShaftPower = gearbox.efficiency() * motorPower;
        CircuitSolution c = electrical(omegaGen);
        double friction = generator.frictionTorque(omegaGen) * omegaGen;
        GeneratorStatus status = generator.status(omegaGen, c.currentAmperes());
        return new PlantSolution(status, omegaGen > 0.0, omegaMotor, omegaGen, motorPower, genShaftPower,
                motorPower - genShaftPower, friction, c.currentAmperes(), generator.emf(omegaGen),
                c.loadVoltageVolts(), c.loadPowerWatts(), c.sourceLossWatts(), c.lineLossWatts(), c.demandMet());
    }
}

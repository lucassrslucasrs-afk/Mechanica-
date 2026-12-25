package com.mechanica.electrical;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mechanica.electrical.motor.MotorDesign;
import com.mechanica.electrical.motor.MotorDesign.Casing;
import com.mechanica.electrical.motor.MotorDesign.Rotor;
import com.mechanica.electrical.motor.MotorGovernor;
import com.mechanica.physics.power.LoadProfile;
import com.mechanica.mechanical.MechanicalNetwork;
import com.mechanica.mechanical.NodeSpec;
import org.junit.jupiter.api.Test;

class MotorGovernorTest {
    private static final MotorDesign COPPER = new MotorDesign(Casing.COMPACT, Rotor.COPPER);
    private static final MotorDesign MAGNET = new MotorDesign(Casing.COMPACT, Rotor.MAGNET);
    private static final MotorDesign BIG = new MotorDesign(Casing.INDUSTRIAL, Rotor.MAGNET);

    private static double demand(MotorDesign d, boolean on, double omega, double volts, int cables) {
        MotorGovernor g = new MotorGovernor();
        for (int i = 0; i < 100; i++) {
            g.update(d, on, omega, volts, cables);
        }
        return g.demand();
    }

    @Test
    void cablesLimitWhatItTakes() {
        assertEquals(135 * 120, demand(COPPER, true, 0, 120, 1), 1.0); // um cabo na rede comum
        assertEquals(COPPER.inputWatts(), demand(COPPER, true, 0, 120, 3), 1.0);
        assertEquals(COPPER.inputWatts(), demand(COPPER, true, 0, 480, 1), 1.0); // alta tensao: um basta
        assertEquals(135 * 480 * 1.0, demand(BIG, true, 0, 480, 1), 1.0);
        assertEquals(BIG.inputWatts(), demand(BIG, true, 0, 480, 2), 1.0);
    }

    @Test
    void itStopsAskingWhenItShould() {
        assertEquals(0.0, demand(COPPER, false, 0, 120, 1));
        assertEquals(0.0, demand(COPPER, true, 0, 60, 1));
        assertEquals(0.0, demand(COPPER, true, 0, 200, 1));
        assertTrue(demand(COPPER, true, 30, 120, 1) < 0.02 * COPPER.inputWatts()); // na rotacao, so se mantem
    }

    /** Mesma carga nos dois: o de imas gasta menos e chega antes. */
    @Test
    void magnetsSaveEnergyAndStartHarder() {
        double[] copper = run(COPPER, 600);
        double[] magnet = run(MAGNET, 600);
        assertTrue(copper[0] > 25 && magnet[0] > 25, copper[0] + ", " + magnet[0]);
        assertEquals(Rotor.COPPER.efficiency() / Rotor.MAGNET.efficiency(), magnet[1] / copper[1], 0.02);
        assertEquals(2.0, MAGNET.startTorque() / COPPER.startTorque(), 1e-9);
        // uma carga que so o arranque de imas vence
        assertTrue(run(COPPER, 3000)[0] < 1.0);
        assertTrue(run(MAGNET, 3000)[2] > 1.0);
    }

    /** @return rotacao final, potencia pedida no fim, e a maior rotacao */
    private static double[] run(MotorDesign d, double loadTorque) {
        MechanicalNetwork shafts = new MechanicalNetwork(2);
        int node = shafts.addNode(NodeSpec.source(d.torque(), 0, 1).withInertia(20).withLoad(new LoadProfile(loadTorque, 0, 0)));
        MotorGovernor g = new MotorGovernor();
        double top = 0;
        for (int i = 0; i < 20 * 60; i++) {
            double omega = shafts.lastState(node).omega();
            g.update(d, true, omega, 480, 1);
            shafts.setInputPower(node, MotorGovernor.useful(d, g.demand()));
            shafts.advance(0.05);
            top = Math.max(top, omega);
        }
        return new double[] {shafts.lastState(node).omega(), g.demand(), top};
    }
}

package com.mechanica.materials.component;

import static org.junit.jupiter.api.Assertions.*;

import com.mechanica.api.component.ComponentType;
import com.mechanica.api.network.Axis;
import com.mechanica.api.network.Face;
import com.mechanica.api.network.NetworkDomain;
import com.mechanica.materials.PhysicalProperties;
import com.mechanica.materials.strength.CircularSection;
import com.mechanica.materials.strength.FailureMode;
import com.mechanica.materials.strength.LoadCase;
import com.mechanica.materials.strength.StrengthCalculator;
import com.mechanica.materials.strength.StructuralStatus;
import com.mechanica.materials.wear.ComponentCondition;
import com.mechanica.materials.wear.WearProfile;
import com.mechanica.materials.wear.WearState;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ComponentTest {
    private static final double T_AMB = 293.15;
    private static final PhysicalProperties IRON = new PhysicalProperties(7870, 4.0, 350, 80, 1.0e7, 449, 800, 0.5);

    private static ComponentSpec spec(ComponentKind k, double quality) {
        return new ComponentSpec(k, IRON, new CircularSection(0.01), quality);
    }

    private static OperatingConditions op(double torque, double axial, double activity, double cps, double lube) {
        return new OperatingConditions(axial, torque, 0, T_AMB, activity, cps, lube);
    }

    private static void near(double expected, double actual, double relTol) {
        assertTrue(Math.abs(expected - actual) <= relTol * Math.abs(expected), expected + " vs " + actual);
    }

    @Test
    void kindTableIsConsistent() {
        Set<String> ids = new HashSet<>();
        for (ComponentKind k : ComponentKind.values()) {
            assertTrue(ids.add(k.id()));
            assertTrue(k.ratedLifeSeconds() >= WearProfile.MIN_LIFE_SECONDS && k.ratedLifeSeconds() <= WearProfile.MAX_LIFE_SECONDS);
            assertEquals(new ComponentType("component.mechanica." + k.id()), k.componentType());
            assertNotNull(k.domain());
            assertNotNull(k.connectionPattern());
            assertNotNull(k.failureMode());
        }
        assertEquals(13, ComponentKind.values().length);
        assertEquals(FailureMode.SLIP, ComponentKind.BELT.failureMode());
        assertEquals(FailureMode.SEIZE, ComponentKind.BEARING.failureMode());
        assertEquals(FailureMode.LEAK, ComponentKind.VALVE.failureMode());
        assertEquals(FailureMode.BURN_OUT, ComponentKind.CONDUCTOR.failureMode());
        assertEquals(NetworkDomain.ELECTRICAL, ComponentKind.INSULATOR.domain());
        assertEquals(NetworkDomain.FLUID, ComponentKind.RESERVOIR.domain());
    }

    @Test
    void faceAxesAndConnectionPatterns() {
        assertEquals(Axis.Y, Face.UP.axis());
        assertEquals(Axis.Y, Face.DOWN.axis());
        assertEquals(Axis.Z, Face.NORTH.axis());
        assertEquals(Axis.X, Face.EAST.axis());
        ConnectionPattern axial = ComponentKind.SHAFT.connectionPattern();
        assertTrue(axial.canConnect(Axis.Y, Face.UP));
        assertTrue(axial.canConnect(Axis.Y, Face.DOWN));
        assertFalse(axial.canConnect(Axis.Y, Face.NORTH));
        ConnectionPattern radial = ComponentKind.BELT.connectionPattern();
        assertFalse(radial.canConnect(Axis.X, Face.EAST));
        assertTrue(radial.canConnect(Axis.X, Face.UP));
        for (Face f : Face.values()) {
            assertTrue(ComponentKind.GEAR.connectionPattern().canConnect(Axis.Z, f));
        }
        // cada padrao axial tem exatamente 2 faces; radial 4; todas 6
        for (Axis a : Axis.values()) {
            int ax = 0, ra = 0;
            for (Face f : Face.values()) {
                if (ConnectionPattern.AXIAL_ENDS.canConnect(a, f)) ax++;
                if (ConnectionPattern.RADIAL_SIDES.canConnect(a, f)) ra++;
            }
            assertEquals(2, ax);
            assertEquals(4, ra);
        }
    }

    @Test
    void ratedCapacitiesGiveExactlyTheNominalSafetyFactor() {
        ComponentSpec s = spec(ComponentKind.SHAFT, 1.0);
        double fsTorque = StrengthCalculator.assess(s.structuralMember(), new LoadCase(0, s.ratedTorqueNewtonMeters(), 0, T_AMB), 0).safetyFactor();
        double fsAxial = StrengthCalculator.assess(s.structuralMember(), new LoadCase(s.ratedAxialForceNewtons(), 0, 0, T_AMB), 0).safetyFactor();
        near(2.0, fsTorque, 1e-9);
        near(2.0, fsAxial, 1e-9);
        assertEquals(ComponentKind.SHAFT.componentType(), s.componentType());
    }

    @Test
    void ratedOperationWearsExactlyAtTheRatedRate() {
        ComponentSpec s = spec(ComponentKind.SHAFT, 1.0); // vida 100 h = 360 000 s
        ComponentStepResult r = ComponentSimulator.step(s, WearState.NEW_COMPONENT,
                op(s.ratedTorqueNewtonMeters(), 0, 1.0, 0, 1.0), 1.0, 3600.0);
        near(3600.0 / 360000.0, r.newState().wear(), 1e-9);
        assertTrue(r.operable());
        // FS = 2,0 na fronteira: NOMINAL ou CAUTION (tolerancia de ponto flutuante)
        assertTrue(r.assessment().status().ordinal() <= StructuralStatus.CAUTION.ordinal());
        assertEquals(0.0, r.newState().fatigueDamage()); // tensao == limite de fadiga: sem dano
    }

    @Test
    void qualityAndIdleAffectWear() {
        ComponentSpec std = spec(ComponentKind.SHAFT, 1.0);
        ComponentSpec fine = spec(ComponentKind.SHAFT, 2.0);
        OperatingConditions o = op(std.ratedTorqueNewtonMeters(), 0, 1.0, 0, 1.0);
        double w1 = ComponentSimulator.step(std, WearState.NEW_COMPONENT, o, 1.0, 600).newState().wear();
        double w2 = ComponentSimulator.step(fine, WearState.NEW_COMPONENT, o, 1.0, 600).newState().wear();
        near(w1 / 2, w2, 1e-9);
        ComponentStepResult idle = ComponentSimulator.step(std, WearState.NEW_COMPONENT,
                op(std.ratedTorqueNewtonMeters(), 0, 0.0, 0, 1.0), 1.0, 600);
        assertEquals(0.0, idle.newState().wear());
    }

    @Test
    void overloadBreaksWithTheCategoryFailureMode() {
        ComponentSpec shaft = spec(ComponentKind.SHAFT, 1.0);
        ComponentStepResult r = ComponentSimulator.step(shaft, WearState.NEW_COMPONENT,
                op(shaft.ratedTorqueNewtonMeters() * 3.0, 0, 1.0, 0, 1.0), 1.0, 0.05);
        assertFalse(r.operable());
        assertEquals(0.0, r.efficiency());
        assertEquals(FailureMode.BREAK, r.assessment().failureMode());
        ComponentSpec belt = spec(ComponentKind.BELT, 1.0);
        ComponentStepResult b = ComponentSimulator.step(belt, WearState.NEW_COMPONENT,
                op(belt.ratedTorqueNewtonMeters() * 3.0, 0, 1.0, 0, 1.0), 1.0, 0.05);
        assertEquals(FailureMode.SLIP, b.assessment().failureMode());
    }

    @Test
    void cyclicOverstressAccumulatesFatigueUntilInoperable() {
        ComponentSpec s = spec(ComponentKind.SHAFT, 1.0);
        // 1,5x o nominal => sigma = 75 % da resistencia => N ~ 39 018 ciclos
        OperatingConditions o = op(s.ratedTorqueNewtonMeters() * 1.5, 0, 1.0, 100.0, 1.0);
        ComponentStepResult half = ComponentSimulator.step(s, WearState.NEW_COMPONENT, o, 1.0, 195.09);
        near(0.5, half.newState().fatigueDamage(), 0.01);
        assertTrue(half.operable());
        ComponentStepResult dead = ComponentSimulator.step(s, half.newState(), o, 1.0, 300.0);
        assertEquals(1.0, dead.newState().fatigueDamage()); // saturado
        assertEquals(ComponentCondition.INOPERABLE, dead.newState().condition());
        assertFalse(dead.operable());
        // mesmo sem carga depois, continua inoperante: fadiga nao e reparavel
        ComponentStepResult after = ComponentSimulator.step(s, dead.newState(), op(0, 0, 0, 0, 1.0), 1.0, 1.0);
        assertFalse(after.operable());
    }

    @Test
    void wornOutComponentIsInoperable() {
        ComponentSpec s = spec(ComponentKind.BEARING, 1.0);
        ComponentStepResult r = ComponentSimulator.step(s, new WearState(1.0, 0, 0), op(0, 0, 0, 0, 1.0), 1.0, 1.0);
        assertFalse(r.operable());
        assertEquals(0.0, r.efficiency());
    }

    @Test
    void wearEfficiencyShowsInHealthyButWornComponent() {
        ComponentSpec s = spec(ComponentKind.SHAFT, 1.0);
        ComponentStepResult r = ComponentSimulator.step(s, new WearState(0.6, 0, 0), op(0, 0, 0, 0, 1.0), 1.0, 1.0);
        assertTrue(r.operable());
        assertTrue(r.efficiency() < 1.0 && r.efficiency() > 0.8);
    }

    @Test
    void rejectsInvalidInputs() {
        assertThrows(IllegalArgumentException.class, () -> spec(ComponentKind.GEAR, 5.0));
        assertThrows(IllegalArgumentException.class, () -> new ComponentSpec(null, IRON, new CircularSection(0.01), 1.0));
        assertThrows(IllegalArgumentException.class, () -> new OperatingConditions(0, 0, 0, 0, 1, 0, 1));
        assertThrows(IllegalArgumentException.class, () -> new OperatingConditions(0, 0, 0, T_AMB, -1, 0, 1));
        assertThrows(IllegalArgumentException.class, () -> new OperatingConditions(0, 0, 0, T_AMB, 1, 0, 1.5));
        assertThrows(IllegalArgumentException.class, () -> ComponentSimulator.step(spec(ComponentKind.GEAR, 1.0),
                WearState.NEW_COMPONENT, op(0, 0, 1, 0, 1), 1.0, -1));
    }
}

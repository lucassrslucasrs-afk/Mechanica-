package com.mechanica.materials.strength;

import static org.junit.jupiter.api.Assertions.*;

import com.mechanica.materials.PhysicalProperties;
import org.junit.jupiter.api.Test;

class StrengthCalculatorTest {
    private static final double T_AMB = 293.15;

    /** Ferro: tracao 350 MPa, Tmax 800 K (valores do Modulo 07). */
    private static final PhysicalProperties IRON =
            new PhysicalProperties(7870, 4.0, 350, 80, 1.0e7, 449, 800, 0.5);

    private static StructuralMember shaft() {
        return new StructuralMember(IRON, new CircularSection(0.01), FailureMode.BREAK);
    }

    private static StructuralAssessment at(double axial, double torque, double mass, double temp, double fatigue) {
        return StrengthCalculator.assess(shaft(), new LoadCase(axial, torque, mass, temp), fatigue);
    }

    private static void near(double expected, double actual, double relTol) {
        assertTrue(Math.abs(expected - actual) <= relTol * Math.abs(expected), expected + " vs " + actual);
    }

    @Test
    void torsionMatchesHandCalculation() {
        // r = 1 cm, T = 100 N·m: tau = 100 / 1.5708e-6 = 63,66 MPa; sigma_eq = sqrt(3) tau = 110,27 MPa; FS = 3,174
        StructuralAssessment a = at(0, 100, 0, T_AMB, 0);
        near(110.27e6, a.equivalentStressPa(), 0.001);
        near(3.174, a.safetyFactor(), 0.002);
        assertEquals(StructuralStatus.NOMINAL, a.status());
        assertNull(a.failureMode());
        assertTrue(a.warnings().isEmpty());
    }

    @Test
    void axialLimitMatchesAreaTimesStrength() {
        double fail = 350e6 * Math.PI * 1e-4; // ~109 956 N
        near(1.0, at(fail, 0, 0, T_AMB, 0).safetyFactor(), 1e-9);
        assertEquals(StructuralStatus.CRITICAL, at(fail * 0.99, 0, 0, T_AMB, 0).status());
        StructuralAssessment broken = at(fail * 1.02, 0, 0, T_AMB, 0);
        assertEquals(StructuralStatus.FAILURE, broken.status());
        assertEquals(FailureMode.BREAK, broken.failureMode());
    }

    @Test
    void supportedMassBecomesWeight() {
        StructuralAssessment byMass = at(0, 0, 1000, T_AMB, 0);
        StructuralAssessment byForce = at(1000 * 9.80665, 0, 0, T_AMB, 0);
        near(byForce.equivalentStressPa(), byMass.equivalentStressPa(), 1e-12);
    }

    @Test
    void signsAreIgnored() {
        near(at(5000, -50, 0, T_AMB, 0).equivalentStressPa(), at(-5000, 50, 0, T_AMB, 0).equivalentStressPa(), 1e-12);
    }

    @Test
    void noLoadMeansInfiniteSafetyFactor() {
        StructuralAssessment a = at(0, 0, 0, T_AMB, 0);
        assertEquals(Double.POSITIVE_INFINITY, a.safetyFactor());
        assertEquals(StructuralStatus.NOMINAL, a.status());
    }

    @Test
    void warningsAppearBeforeFailureAsLoadIncreases() {
        StructuralStatus previous = StructuralStatus.NOMINAL;
        double previousSf = Double.POSITIVE_INFINITY;
        boolean sawCaution = false, sawCritical = false, sawFailure = false;
        for (double torque = 0; torque <= 400; torque += 1.0) {
            StructuralAssessment a = at(0, torque, 0, T_AMB, 0);
            assertTrue(a.safetyFactor() <= previousSf, "FS deve cair com a carga");
            assertTrue(a.status().ordinal() >= previous.ordinal(), "estado nao pode melhorar com mais carga");
            if (a.status() == StructuralStatus.CAUTION) sawCaution = true;
            if (a.status() == StructuralStatus.CRITICAL) { assertTrue(sawCaution); sawCritical = true; }
            if (a.status() == StructuralStatus.FAILURE) { assertTrue(sawCritical); sawFailure = true; }
            previous = a.status();
            previousSf = a.safetyFactor();
        }
        assertTrue(sawCaution && sawCritical && sawFailure);
    }

    @Test
    void temperatureDeratingAnchors() {
        assertEquals(1.0, StrengthCalculator.temperatureDerating(293.15, 800));
        assertEquals(1.0, StrengthCalculator.temperatureDerating(400, 800));
        near(0.75, StrengthCalculator.temperatureDerating(600, 800), 1e-12);
        near(0.5, StrengthCalculator.temperatureDerating(800, 800), 1e-12);
        near(0.25, StrengthCalculator.temperatureDerating(900, 800), 1e-12);
        assertEquals(0.0, StrengthCalculator.temperatureDerating(1000, 800));
        assertEquals(0.0, StrengthCalculator.temperatureDerating(2000, 800));
        double prev = 1.0;
        for (double t = 100; t < 1200; t += 5) {
            double d = StrengthCalculator.temperatureDerating(t, 800);
            assertTrue(d <= prev + 1e-12 && d >= 0.0 && d <= 1.0);
            prev = d;
        }
    }

    @Test
    void overheatingRaisesAlertsAndEventuallyFails() {
        StructuralAssessment warm = at(0, 50, 0, 900, 0);
        assertTrue(warm.warnings().contains(StructuralWarning.OVERTEMPERATURE));
        assertTrue(warm.status().ordinal() >= StructuralStatus.CRITICAL.ordinal());
        near(0.25, warm.temperatureDerating(), 1e-12);
        StructuralAssessment melted = at(0, 0, 0, 1100, 0);
        assertEquals(StructuralStatus.FAILURE, melted.status());
        assertEquals(0.0, melted.safetyFactor());
        assertEquals(FailureMode.BREAK, melted.failureMode());
    }

    @Test
    void fatigueFollowsSnCurveAndMiner() {
        double limit = 350e6;
        assertEquals(0.0, StrengthCalculator.fatigueDamage(0.5 * limit, 1e12, limit)); // abaixo do limite de fadiga
        // 75 % da resistencia: N = 1e6 (0,5/0,75)^8 = 39 018 ciclos
        near(1.0, StrengthCalculator.fatigueDamage(0.75 * limit, 39018, limit), 0.001);
        near(0.5, StrengthCalculator.fatigueDamage(0.75 * limit, 39018 / 2.0, limit), 0.001);
        assertEquals(0.0, StrengthCalculator.fatigueDamage(0.9 * limit, 0, limit));
        assertTrue(StrengthCalculator.fatigueDamage(0.9 * limit, 100, limit) > StrengthCalculator.fatigueDamage(0.8 * limit, 100, limit));
        near(60.0, StrengthCalculator.cyclesFromRotation(120, 30), 1e-12);
    }

    @Test
    void accumulatedFatigueDrivesStatus() {
        assertEquals(StructuralStatus.NOMINAL, at(0, 10, 0, T_AMB, 0.49).status());
        StructuralAssessment caution = at(0, 10, 0, T_AMB, 0.6);
        assertEquals(StructuralStatus.CAUTION, caution.status());
        assertTrue(caution.warnings().contains(StructuralWarning.FATIGUE_ADVANCED));
        assertEquals(StructuralStatus.CRITICAL, at(0, 10, 0, T_AMB, 0.9).status());
        StructuralAssessment dead = at(0, 10, 0, T_AMB, 1.0);
        assertEquals(StructuralStatus.FAILURE, dead.status());
        assertEquals(FailureMode.BREAK, dead.failureMode());
    }

    @Test
    void failureModeComesFromTheMemberCategory() {
        StructuralMember belt = new StructuralMember(IRON, new CircularSection(0.01), FailureMode.SLIP);
        StructuralAssessment a = StrengthCalculator.assess(belt, new LoadCase(0, 1000, 0, T_AMB), 0);
        assertEquals(StructuralStatus.FAILURE, a.status());
        assertEquals(FailureMode.SLIP, a.failureMode());
    }

    @Test
    void rejectsInvalidInputs() {
        assertThrows(IllegalArgumentException.class, () -> new CircularSection(0));
        assertThrows(IllegalArgumentException.class, () -> new CircularSection(5));
        assertThrows(IllegalArgumentException.class, () -> new LoadCase(Double.NaN, 0, 0, 300));
        assertThrows(IllegalArgumentException.class, () -> new LoadCase(0, 0, -1, 300));
        assertThrows(IllegalArgumentException.class, () -> new LoadCase(0, 0, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> at(0, 0, 0, T_AMB, -0.1));
        assertThrows(IllegalArgumentException.class, () -> new StructuralMember(null, new CircularSection(0.01), FailureMode.BREAK));
    }
}

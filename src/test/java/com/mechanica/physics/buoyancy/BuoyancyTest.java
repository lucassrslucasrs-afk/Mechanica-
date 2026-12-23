package com.mechanica.physics.buoyancy;

import static org.junit.jupiter.api.Assertions.*;

import com.mechanica.api.network.Face;
import com.mechanica.fluid.FluidPhase;
import com.mechanica.fluid.FluidProperties;
import com.mechanica.physics.aero.BodyDrag;
import com.mechanica.physics.aero.FlightAxes;
import com.mechanica.physics.body.BodyState;
import com.mechanica.physics.body.MassProperties;
import com.mechanica.physics.body.RigidBody;
import com.mechanica.physics.propulsion.AirState;
import com.mechanica.structures.selection.GridPos;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.joml.Quaterniond;
import org.joml.Vector3d;
import org.junit.jupiter.api.Test;

class BuoyancyTest {
    private static final FluidProperties HYDROGEN = new FluidProperties(FluidPhase.GAS, 0, 0.002016, 8.8e-6, 14300, 80, 3000);
    private static final FluidProperties HELIUM = new FluidProperties(FluidPhase.GAS, 0, 0.0040026, 1.96e-5, 5193, 80, 3000);
    private static final FluidProperties AIR = new FluidProperties(FluidPhase.GAS, 0, 0.02897, 1.8e-5, 1005, 80, 3000);
    private static final Atmosphere SEA = Atmosphere.still(0, 1);
    private static final Vector3d UP = new Vector3d(0, 1, 0);
    private static final FlightAxes AXES = new FlightAxes(new Vector3d(0, 0, 1), UP);
    private static final EnvelopeSpec SKIN = EnvelopeSpec.CANVAS;

    /** Casca de uma caixa com interior sx × sy × sz a partir de (0,0,0). */
    private static Set<GridPos> shell(int sx, int sy, int sz) {
        Set<GridPos> s = new HashSet<>();
        for (int x = -1; x <= sx; x++) {
            for (int y = -1; y <= sy; y++) {
                for (int z = -1; z <= sz; z++) {
                    if (x < 0 || y < 0 || z < 0 || x == sx || y == sy || z == sz) {
                        s.add(new GridPos(x, y, z));
                    }
                }
            }
        }
        return s;
    }

    private static List<Compartment> find(Set<GridPos> skin) {
        return EnvelopeFinder.find(skin, Set.of(), Face.UP);
    }

    private static MassProperties mass(Set<GridPos> skin, double cargoKg, double cx, double cy, double cz) {
        MassProperties.Accumulator m = new MassProperties.Accumulator();
        skin.stream().sorted().forEach(p -> m.addBlock(SKIN.skinKgPerBlock(), p.x() + 0.5, p.y() + 0.5, p.z() + 0.5));
        return m.addBlock(cargoKg, cx, cy, cz).build();
    }

    private static GasCell full(Compartment c, FluidProperties gas, double fraction) {
        GasCell g = new GasCell(c, SKIN, gas, 0, 288.15);
        g.fill(fraction * SEA.pressurePa() * c.volume() / (gas.specificGasConstant() * 288.15), 288.15, SEA);
        return g;
    }

    // ---------- envelopes ----------

    @Test
    void closedEnvelopeHasVolumeAndSkin() {
        List<Compartment> c = find(shell(5, 6, 7));
        assertEquals(1, c.size());
        assertEquals(210, c.get(0).volume(), 0);
        assertEquals(2 * (30 + 35 + 42), c.get(0).skinArea(), 0);
        assertFalse(c.get(0).open());
    }

    @Test
    void holeOnTopLeaksHoleBelowDoesNot() {
        Set<GridPos> top = shell(5, 6, 5);
        top.remove(new GridPos(2, 6, 2));
        assertTrue(find(top).isEmpty());
        Set<GridPos> bottom = shell(5, 6, 5);
        bottom.remove(new GridPos(2, -1, 2));
        List<Compartment> c = find(bottom);
        assertEquals(1, c.size());
        assertTrue(c.get(0).open());
        assertEquals(151, c.get(0).volume(), 0); // a boca tem um bloco de espessura
        Set<GridPos> side = shell(5, 6, 5);
        side.remove(new GridPos(-1, 2, 2)); // furo do lado: so segura acima dele
        assertEquals(75, find(side).get(0).volume(), 0);
        // de cabeca para baixo, o furo de baixo vira o de cima
        assertTrue(EnvelopeFinder.find(bottom, Set.of(), Face.DOWN).isEmpty());
        assertEquals(151, EnvelopeFinder.find(top, Set.of(), Face.DOWN).get(0).volume(), 0);
    }

    @Test
    void bulkheadsSplitAndFramesOnlyTakeSpace() {
        Set<GridPos> s = shell(4, 4, 9);
        for (int x = 0; x < 4; x++) {
            for (int y = 0; y < 4; y++) {
                s.add(new GridPos(x, y, 4));
            }
        }
        List<Compartment> c = find(s);
        assertEquals(2, c.size());
        assertEquals(64, c.get(0).volume(), 0);
        assertEquals(64, c.get(1).volume(), 0);
        Set<GridPos> frame = new HashSet<>();
        for (int x = 0; x < 4; x++) {
            for (int y = 0; y < 4; y++) {
                frame.add(new GridPos(x, y, 2)); // parede porosa: ocupa, mas nao divide
            }
        }
        List<Compartment> framed = EnvelopeFinder.find(shell(4, 4, 5), frame, Face.UP);
        assertEquals(1, framed.size());
        assertEquals(64, framed.get(0).volume(), 0);
    }

    @Test
    void roundShapesWorkAndBigOnesAreFast() {
        Set<GridPos> s = new HashSet<>();
        int inside = 0;
        for (int x = -14; x <= 14; x++) {
            for (int y = -14; y <= 14; y++) {
                for (int z = -40; z <= 40; z++) {
                    double r = Math.sqrt(x * x + y * y + z * z / 9.0);
                    if (r <= 11) {
                        inside++;
                    } else if (r <= 13) {
                        s.add(new GridPos(x, y, z));
                    }
                }
            }
        }
        long t = System.nanoTime();
        List<Compartment> c = find(s);
        double ms = (System.nanoTime() - t) / 1e6;
        assertEquals(1, c.size());
        assertEquals(inside, c.get(0).volume(), 0);
        assertTrue(c.get(0).gasCenter(UP, inside).length() < 1); // centro perto do meio (0,5; 0,5; 0,5)
        assertTrue(ms < 1000, ms + " ms");
    }

    // ---------- gas ----------

    @Test
    void liftMatchesArchimedes() {
        Compartment c = find(shell(10, 10, 10)).get(0);
        // 1000 m³ ao nivel do mar: hidrogenio ~1,14 t, helio ~1,06 t
        assertEquals(1000 * SEA.density() * (1 - 0.002016 / 0.02897), full(c, HYDROGEN, 1).liftKg(SEA), 1e-6);
        assertEquals(1140, full(c, HYDROGEN, 1).liftKg(SEA), 5);
        assertEquals(1056, full(c, HELIUM, 1).liftKg(SEA), 5);
        assertEquals(0, new GasCell(c, SKIN, HELIUM, 0, 288).liftKg(SEA), 0);
        assertEquals(0, full(c, AIR, 1).liftKg(SEA), 1e-9);
        assertEquals(0.5 * full(c, HELIUM, 1).liftKg(SEA), full(c, HELIUM, 0.5).liftKg(SEA), 1e-9);
    }

    @Test
    void risingExpandsTheGasAndVentsOnlyWhenFull() {
        Compartment c = find(shell(10, 10, 10)).get(0);
        GasCell g = full(c, HELIUM, 0.8);
        double lift = g.liftKg(SEA);
        Atmosphere mid = Atmosphere.still(1500, 1);
        assertEquals(0, g.update(mid, 0, 1, 0.05), 0);
        assertEquals(lift, g.liftKg(mid), 1e-6); // enquanto ha folga, a sustentacao nao muda
        Atmosphere high = Atmosphere.still(5000, 1);
        double before = g.massKg();
        double lost = g.update(high, 0, 1, 0.05);
        assertTrue(lost > 0);
        assertEquals(before, g.massKg() + lost, 1e-9);
        assertTrue(g.liftKg(high) < lift);
        assertTrue(g.liftKg(SEA) < lift); // descendo, o gas perdido faz falta
    }

    @Test
    void hotAirBalloonHeatsCoolsAndBreathes() {
        Set<GridPos> s = shell(17, 17, 17);
        for (int x = 6; x < 11; x++) {
            for (int z = 6; z < 11; z++) {
                s.remove(new GridPos(x, -1, z));
            }
        }
        Compartment c = find(s).get(0);
        assertTrue(c.open());
        GasCell g = new GasCell(c, SKIN, AIR, 0, 288.15);
        double watts = 5.0 * c.skinArea() * 85; // regime a 100 °C
        double last = -1;
        for (int i = 0; i < 20 * 3600; i++) {
            g.update(SEA, watts, 1, 0.05);
            if (i % 1200 == 0) {
                assertTrue(g.liftKg(SEA) > last - 1e-9);
                last = g.liftKg(SEA);
            }
        }
        assertEquals(373.15, g.kelvin(), 0.5);
        assertEquals(c.volume() * SEA.density() * (1 - 288.15 / 373.15), g.liftKg(SEA), 10);
        for (int i = 0; i < 20 * 3600; i++) {
            g.update(SEA, 0, 1, 0.05);
        }
        assertEquals(288.15, g.kelvin(), 0.5);
        assertEquals(c.volume() * SEA.density(), g.massKg(), 10); // voltou a encher de ar frio
        assertEquals(0, g.liftKg(SEA), 10); // resto de calor
    }

    @Test
    void openEnvelopeSpillsWhenTippedOver() {
        Set<GridPos> s = shell(6, 6, 6);
        s.remove(new GridPos(3, -1, 3));
        GasCell open = full(find(s).get(0), HYDROGEN, 1);
        assertEquals(0, open.update(SEA, 0, 0.7, 0.05), 1e-9);
        assertTrue(open.update(SEA, 0, 0.25, 0.05) > 0);
        open.update(SEA, 0, -1, 0.05);
        assertEquals(0, open.massKg(), 0);
        GasCell closed = full(find(shell(6, 6, 6)).get(0), HYDROGEN, 1);
        assertEquals(0, closed.update(SEA, 0, -1, 0.05), 0);
    }

    @Test
    void fillingStopsAtCapacityAndMixesTemperature() {
        Compartment c = find(shell(5, 5, 5)).get(0);
        GasCell g = new GasCell(c, SKIN, HELIUM, 0, 288.15);
        assertEquals(5, g.fill(5, 300, SEA), 0);
        assertEquals(5, g.fill(5, 400, SEA), 0);
        assertEquals(350, g.kelvin(), 1e-9);
        double taken = g.fill(1000, 288.15, SEA);
        assertTrue(taken < 1000);
        assertEquals(0, g.fill(1, 288.15, SEA), 1e-9);
        assertEquals(0, g.update(SEA, 0, 1, 1e-6), 1e-6); // cabe exatamente
        assertEquals(10 + taken, g.massKg(), 1e-9);
        assertEquals(3, g.vent(3), 0);
    }

    // ---------- distribuicao ----------

    @Test
    void gasGoesToTheHighestPartContinuously() {
        Compartment c = find(shell(4, 4, 20)).get(0);
        Vector3d level = c.gasCenter(UP, 160);
        assertEquals(10, level.z, 1e-9);
        assertEquals(3, level.y, 1e-9); // metade de cima
        assertEquals(new Vector3d(2, 2, 10).distance(c.gasCenter(UP, 320)), 0, 1e-9);
        double last = 10;
        for (int deg = 1; deg <= 60; deg++) {
            double a = Math.toRadians(deg);
            double z = c.gasCenter(new Vector3d(0, Math.cos(a), Math.sin(a)), 160).z; // +Z mais alto
            assertTrue(z >= last - 1e-9 && z - last < 1.5, deg + ": " + last + " -> " + z);
            last = z;
        }
        assertTrue(last > 13);
        assertTrue(c.gasCenter(new Vector3d(0, Math.cos(1), Math.sin(1)), 0).z > 17);
    }

    @Test
    void bulkheadsMakeAPartlyFilledShipStable() {
        Set<GridPos> plain = shell(6, 6, 40);
        Set<GridPos> split = new HashSet<>(plain);
        for (int z = 8; z < 40; z += 8) {
            for (int x = 0; x < 6; x++) {
                for (int y = 0; y < 6; y++) {
                    split.add(new GridPos(x, y, z));
                }
            }
        }
        List<BuoyancyAnalysis> r = new ArrayList<>();
        for (Set<GridPos> s : List.of(plain, split)) {
            List<GasCell> cells = find(s).stream().map(c -> full(c, HELIUM, 0.6)).toList();
            r.add(BuoyancyAnalysis.of(new Aerostat(mass(s, 200, 3, -2, 20), cells), SEA, AXES));
        }
        assertFalse(r.get(0).stable());
        assertTrue(r.get(1).stable(), "" + r.get(1));
    }

    // ---------- voo ----------

    private static final class Ship {
        final Set<GridPos> skin;
        final Aerostat gas;
        final RigidBody body;
        final BodyDrag drag;

        Ship(Set<GridPos> skin, FluidProperties kind, double fraction, double cargo, double cz, double altitude) {
            this.skin = skin;
            List<GasCell> cells = find(skin).stream().map(c -> full(c, kind, fraction)).toList();
            MassProperties dry = mass(skin, cargo, 5, -2, cz);
            gas = new Aerostat(dry, cells);
            body = new RigidBody(dry, BodyState.atRest(new Vector3d(0, altitude, 0)));
            drag = new BodyDrag(skin);
        }

        void fly(double seconds) {
            for (int i = 0; i < seconds * 20; i++) {
                double y = body.position().y();
                gas.update(body, Atmosphere.still(y, 1), null, UP, 1, 0.05);
                drag.apply(body, AirState.still(y, 1));
                body.step(0.05);
            }
        }

        Vector3d axis(double x, double y, double z) {
            return body.orientation().transform(new Vector3d(x, y, z), new Vector3d());
        }
    }

    @Test
    void neutralShipHoversAndLightShipClimbsToItsCeiling() {
        Set<GridPos> s = shell(10, 10, 20);
        double lift = full(find(s).get(0), HELIUM, 0.9).liftKg(SEA);
        double cargo = lift - s.size() * SKIN.skinKgPerBlock();
        assertTrue(cargo > 500);
        Ship neutral = new Ship(s, HELIUM, 0.9, cargo, 10, 100);
        neutral.fly(60);
        assertEquals(0, neutral.body.velocity().length(), 0.05);
        assertEquals(100, neutral.gas.stateToSave(neutral.body).position().y(), 1);
        Ship light = new Ship(s, HELIUM, 0.9, cargo - 300, 10, 100);
        double ceiling = BuoyancyAnalysis.ceiling(light.gas, 1).orElseThrow();
        assertTrue(ceiling > 1000 && ceiling < 5000, "" + ceiling);
        light.fly(1800);
        assertEquals(ceiling, light.gas.stateToSave(light.body).position().y(), 60);
        assertTrue(BuoyancyAnalysis.ceiling(new Ship(s, HELIUM, 0.9, cargo + 50, 10, 0).gas, 1).isEmpty());
    }

    @Test
    void trimAndPeriodMatchTheSimulation() {
        Set<GridPos> s = shell(10, 10, 20);
        Ship ship = new Ship(s, HYDROGEN, 1, 1100, 9.5, 100); // carga um pouco atras: nariz sobe
        BuoyancyAnalysis a = BuoyancyAnalysis.of(ship.gas, Atmosphere.still(100, 1), AXES);
        assertTrue(a.stable());
        assertTrue(a.trimPitchRad() > 0.01, "" + a);
        assertEquals(ship.gas.dryMass().massKg() + a.spareLiftKg(), full(find(s).get(0), HYDROGEN, 1).liftKg(Atmosphere.still(100, 1)), 2);
        // primeiro balanco: sai do nivel, passa pelo equilibrio e volta em um periodo
        double max = 0;
        int peak = 0;
        for (int i = 0; i < a.pitchPeriodSeconds() * 20; i++) {
            ship.fly(0.05);
            double pitch = Math.asin(ship.axis(0, 0, 1).y);
            if (pitch > max) {
                max = pitch;
                peak = i;
            }
        }
        assertEquals(0.5 * a.pitchPeriodSeconds(), peak * 0.05, 0.1 * a.pitchPeriodSeconds());
        assertTrue(max > a.trimPitchRad() && max < 2.1 * a.trimPitchRad(), max + " " + a);
    }

    @Test
    void tippedShipRightsItself() {
        Ship ship = new Ship(shell(10, 10, 20), HYDROGEN, 1, 1500, 10, 100);
        RigidBody b = ship.body;
        BodyState tipped = new BodyState(new Vector3d(b.position()), new Quaterniond().fromAxisAngleRad(0, 0, 1, 1.0), new Vector3d(), new Vector3d());
        RigidBody start = new RigidBody(ship.gas.dryMass(), tipped);
        double worst = 1;
        for (int i = 0; i < 20 * 600; i++) {
            ship.gas.update(start, SEA, null, UP, 1, 0.05);
            ship.drag.apply(start, AirState.still(0, 1));
            start.step(0.05);
            if (i > 20 * 500) {
                worst = Math.min(worst, start.orientation().transform(new Vector3d(0, 1, 0), new Vector3d()).y);
            }
        }
        assertTrue(worst > 0.97, "" + worst);
    }

    // ---------- dano e persistencia ----------

    @Test
    void punctureEmptiesOnlyItsCompartment() {
        Set<GridPos> s = shell(6, 6, 17);
        for (int x = 0; x < 6; x++) {
            for (int y = 0; y < 6; y++) {
                s.add(new GridPos(x, y, 8));
            }
        }
        List<GasCell> cells = find(s).stream().map(c -> full(c, HELIUM, 1)).toList();
        Aerostat ship = new Aerostat(mass(s, 100, 3, -2, 8), cells);
        double each = cells.get(0).massKg();
        s.remove(new GridPos(2, 6, 2));
        assertEquals(each, ship.rebuild(find(s), SEA), 1e-9);
        assertEquals(1, ship.cells().size());
        assertEquals(each, ship.cells().get(0).massKg(), 1e-9);
        // tirar a divisoria nao cria nem perde gas
        Set<GridPos> whole = shell(6, 6, 17);
        assertEquals(0, ship.rebuild(find(whole), SEA), 1e-9);
        assertEquals(612, ship.cells().get(0).space().volume(), 0);
        // rasgado de vez: vira so peso
        whole.removeIf(p -> p.y() == 6);
        assertEquals(each, ship.rebuild(find(whole), SEA), 1e-9);
        RigidBody b = new RigidBody(ship.dryMass(), BodyState.atRest(new Vector3d()));
        ship.update(b, SEA, null, UP, 1, 0.05);
        assertEquals(-9.80665 * ship.dryMass().massKg(), b.force().y(), 1e-6); // so peso
    }

    @Test
    void savingAndLoadingKeepsTheShipInPlace() {
        Ship a = new Ship(shell(10, 10, 20), HELIUM, 0.7, 700, 9, 100);
        a.fly(20);
        BodyState saved = a.gas.stateToSave(a.body);
        List<GasCell> cells = a.gas.cells().stream().map(c -> new GasCell(c.space(), SKIN, c.gas(), c.massKg(), c.kelvin())).toList();
        Aerostat gas = new Aerostat(a.gas.dryMass(), cells);
        RigidBody b = new RigidBody(gas.dryMass(), saved);
        Vector3d p = a.body.toWorld(new Vector3d(), new Vector3d());
        assertTrue(p.distance(b.toWorld(new Vector3d(), new Vector3d())) < 1e-9);
        gas.update(b, SEA, null, UP, 1, 0.05); // troca a massa sem mover os blocos
        assertTrue(p.distance(b.toWorld(new Vector3d(), new Vector3d())) < 1e-9);
    }

    @Test
    void invalidInputsAreRejected() {
        Compartment c = find(shell(3, 3, 3)).get(0);
        FluidProperties water = new FluidProperties(FluidPhase.LIQUID, 1000, 0, 1e-3, 4186, 273, 373);
        assertThrows(IllegalArgumentException.class, () -> new GasCell(c, SKIN, water, 0, 300));
        assertThrows(IllegalArgumentException.class, () -> new GasCell(c, SKIN, HELIUM, -1, 300));
        assertThrows(IllegalArgumentException.class, () -> new GasCell(c, SKIN, HELIUM, 1, Double.NaN));
        assertThrows(IllegalArgumentException.class, () -> new Atmosphere(0, 288));
        assertThrows(IllegalArgumentException.class, () -> new EnvelopeSpec(0, 1, 1));
        assertThrows(IllegalArgumentException.class, () -> new Aerostat(mass(shell(3, 3, 3), 1, 0, 0, 0), List.of()));
        assertTrue(find(Set.of()).isEmpty());
        assertThrows(IllegalArgumentException.class, () -> full(c, HELIUM, 1).update(SEA, Double.NaN, 1, 0.05));
    }
}

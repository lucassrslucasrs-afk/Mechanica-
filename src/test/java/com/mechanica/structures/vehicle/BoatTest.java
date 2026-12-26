package com.mechanica.structures.vehicle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mechanica.api.network.Face;
import com.mechanica.physics.buoyancy.Hull;
import com.mechanica.physics.collision.CellShape;
import com.mechanica.physics.collision.TerrainView;
import com.mechanica.structures.selection.GridPos;
import com.mechanica.structures.vehicle.VehicleBlock.Kind;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Barcos numa lagoa funda: a agua vai de y = -20 a -0,1. A frente e o norte. */
class BoatTest {
    private static final double SURFACE = -0.1;
    private static final TerrainView LAKE = new TerrainView() {
        @Override
        public boolean isLoaded(GridPos pos) {
            return true;
        }

        @Override
        public CellShape shape(GridPos pos) {
            return pos.y() < -20 ? CellShape.FULL : CellShape.EMPTY;
        }

        @Override
        public double waterTop(GridPos pos) {
            return pos.y() >= 0 || pos.y() < -20 ? 0.0 : pos.y() == -1 ? 1.0 + SURFACE : 1.0;
        }
    };

    private static final class Boat {
        final VehicleBuilderTest.Craft craft = new VehicleBuilderTest.Craft();
        final Set<GridPos> sealed = new HashSet<>();
        final Set<GridPos> sloped = new HashSet<>();

        void hull(int x, int y, int z, boolean slope) {
            craft.plain(12, x, y, z);
            sealed.add(new GridPos(x, y, z));
            if (slope) {
                sloped.add(new GridPos(x, y, z));
            }
        }

        /** Casco de 5 x 9 com bordas de um bloco, motor no meio, helice e leme atras. */
        static Boat open(boolean sharp, boolean rods, double extra) {
            Boat b = new Boat();
            for (int x = -2; x <= 2; x++) {
                for (int z = 0; z < 9; z++) {
                    b.hull(x, 0, z, sharp && z == 0);
                    if (Math.abs(x) == 2 || z == 0 || z == 8) {
                        if (x != 0 || z != 8) {
                            b.hull(x, 1, z, sharp && z == 0);
                        }
                    }
                }
            }
            VehicleBuilderTest.Craft c = b.craft;
            c.put(VehicleBlock.of(Kind.COCKPIT), 40, 0, 1, 2).plain(15, 0, 1, 3).plain(extra, 0, 1, 1);
            c.engineAlong(0, 1, 6).ends(Face.NORTH, Face.SOUTH, 0, 1, 7).plain(20, 0, 1, 7);
            b.hull(0, 1, 8, false); // o eixo atravessa a popa numa caixa vedada
            c.ends(Face.NORTH, Face.SOUTH, 0, 1, 8);
            c.joint(Face.NORTH, Face.DOWN, 0, 1, 9).joint(Face.UP, Face.SOUTH, 0, -1, 9);
            c.plain(20, 0, 0, 9).ends(Face.UP, Face.DOWN, 0, 0, 9);
            c.propeller(Face.SOUTH, PropellerSize.SCREW, 0, -1, 10);
            c.put(new VehicleBlock(Kind.RUDDER, null, true, null), 15, 0, -1, 11);
            if (rods) { // por cima, do painel ate o leme
                c.rod(0, 2, 2);
                for (int z = 3; z <= 11; z++) {
                    c.rod(0, 2, z);
                }
                c.rod(0, 1, 11).rod(0, 0, 11);
            }
            c.terrain = LAKE;
            c.ready(new GridPos(0, 1, 3), 0);
            c.vehicle.setWater(100);
            Map<GridPos, Double> volumes = new HashMap<>();
            c.masses.forEach((p, kg) -> volumes.put(p, b.sealed.contains(p) ? b.sloped.contains(p) ? 0.5 : 1.0 : Math.min(1.0, kg / 3000)));
            c.hull = new Hull(volumes, b.sealed, b.sloped, c.vehicle.axes());
            return b;
        }
    }

    @Test
    void aHullKeepsItsInsideDry() {
        Hull h = Boat.open(true, true, 1).craft.hull;
        assertEquals(3 * 7, h.dry().size());
        assertTrue(h.dry().contains(new GridPos(0, 1, 4)) && !h.dry().contains(new GridPos(0, 2, 4)));
        Boat holed = new Boat();
        for (int x = 0; x < 4; x++) {
            for (int z = 0; z < 4; z++) {
                if (x != 1 || z != 1) {
                    holed.hull(x, 0, z, false);
                }
                if (x == 0 || x == 3 || z == 0 || z == 3) {
                    holed.hull(x, 1, z, false);
                }
            }
        }
        Map<GridPos, Double> volumes = new HashMap<>();
        holed.sealed.forEach(p -> volumes.put(p, 1.0));
        holed.craft.put(VehicleBlock.of(Kind.COCKPIT), 40, 0, 2, 0).plain(15, 0, 2, 1).ready(new GridPos(0, 2, 1), 0);
        assertTrue(new Hull(volumes, holed.sealed, Set.of(), holed.craft.vehicle.axes()).dry().isEmpty());
    }

    /** Parado, o barco afunda ate deslocar o proprio peso, nivelado, e ali fica. */
    @Test
    void itFloatsWhereItsWeightSays() {
        VehicleBuilderTest.Craft c = Boat.open(true, true, 100).craft;
        c.vehicle.setRunning(false);
        assertEquals(VehicleKind.BOAT, c.vehicle.kind());
        assertEquals(VehicleBuilder.Advice.NONE, VehicleBuilder.advice(c.vehicle, c.mass, c.drag));
        c.run(0, 0, 0, 25);
        double keel = c.body.position().y() - c.mass.center().y();
        double draft = SURFACE - keel;
        double expected = c.mass.massKg() / 100 / (45 - 2.5); // a primeira camada, com a proa valendo metade
        assertTrue(Math.abs(draft - expected) < 0.12, draft + " m, esperado " + expected);
        assertTrue(c.body.velocity().length() < 0.02, "" + c.body.velocity());
        assertTrue(Math.abs(c.vehicle.instruments().rollDegrees()) < 1 && Math.abs(c.vehicle.instruments().pitchDegrees()) < 8, c.vehicle.instruments().toString());
        assertEquals(0, c.hull.flooded(), 0);
    }

    @Test
    void itSailsTurnsAndStops() {
        VehicleBuilderTest.Craft c = Boat.open(true, true, 100).craft;
        c.run(0, 0, 0, 5);
        c.run(1, 0, 0, 15);
        double fast = c.speed();
        assertTrue(fast > 6 && fast < 25, "" + fast);
        double h = c.vehicle.instruments().headingDegrees();
        c.run(1, 1, 0, 4);
        double turned = Math.IEEEremainder(c.vehicle.instruments().headingDegrees() - h, 360);
        assertTrue(turned > 25, "virou " + turned);
        assertTrue(Math.abs(c.vehicle.instruments().rollDegrees()) < 20, "" + c.vehicle.instruments().rollDegrees());
        c.run(0, 0, 1, 10);
        assertTrue(Math.abs(c.speed()) < 0.5, "" + c.speed());
        c.run(-1, 0, 0, 8);
        assertTrue(c.speed() < -1, "" + c.speed());
        assertEquals(0, c.hull.flooded(), 0);
    }

    /** Do lado certo tambem parado, com a agua da helice no leme; e sem barra o leme nao obedece. */
    @Test
    void theRudderNeedsARod() {
        Boat free = Boat.open(true, false, 100);
        assertEquals(VehicleBuilder.Advice.NO_RUDDER, VehicleBuilder.advice(free.craft.vehicle, free.craft.mass, free.craft.drag));
        free.craft.run(1, 0, 0, 5);
        double h = free.craft.vehicle.instruments().headingDegrees();
        free.craft.run(1, 1, 0, 4);
        assertEquals(0, Math.IEEEremainder(free.craft.vehicle.instruments().headingDegrees() - h, 360), 1.5);
    }

    @Test
    void aSharpBowIsFaster() {
        VehicleBuilderTest.Craft sharp = Boat.open(true, true, 100).craft;
        VehicleBuilderTest.Craft blunt = Boat.open(false, true, 100).craft;
        sharp.run(1, 0, 0, 20);
        blunt.run(1, 0, 0, 20);
        assertTrue(sharp.speed() > 1.2 * blunt.speed(), sharp.speed() + " contra " + blunt.speed());
    }

    /** Carga demais: a agua passa da borda, o casco enche e ele vai para o fundo. */
    @Test
    void tooMuchCargoSinksIt() {
        VehicleBuilderTest.Craft c = Boat.open(true, true, 9000).craft;
        assertTrue(c.mass.massKg() > 100 * c.hull.capacity());
        c.run(0, 0, 0, 30);
        assertTrue(c.hull.flooded() > 0.9, "" + c.hull.flooded());
        assertTrue(c.body.position().y() < -15, "" + c.body.position().y());
    }
}

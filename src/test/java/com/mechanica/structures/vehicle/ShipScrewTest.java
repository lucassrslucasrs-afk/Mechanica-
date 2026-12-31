package com.mechanica.structures.vehicle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.joml.Vector3d;
import org.junit.jupiter.api.Test;

/** A helice de navio: a maior de agua, e a que aguenta os motores fortes. */
class ShipScrewTest {
    @Test
    void isTheBiggestMarineScrew() {
        assertTrue(PropellerSize.SHIP_SCREW.marine());
        assertEquals(7, PropellerSize.SHIP_SCREW.diameter());
        for (PropellerSize p : PropellerSize.values()) {
            if (p != PropellerSize.SHIP_SCREW && p.marine()) {
                assertTrue(PropellerSize.SHIP_SCREW.maxWatts() > p.maxWatts(), p.name());
                assertTrue(PropellerSize.SHIP_SCREW.diameter() > p.diameter(), p.name());
            }
        }
    }

    @Test
    void hasTheWidestDisc() {
        Screw small = new Screw(new Vector3d(), new Vector3d(0, 0, -1), 1.0e6, 3.0);
        Screw ship = new Screw(new Vector3d(), new Vector3d(0, 0, -1), 1.0e6, 7.0);
        assertEquals(0.0, ship.omega(), 1e-12); // parada, nenhuma gira
        assertTrue(ship.radius() > small.radius());
    }
}

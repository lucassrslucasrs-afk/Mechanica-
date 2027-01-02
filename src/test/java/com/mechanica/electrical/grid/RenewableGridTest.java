package com.mechanica.electrical.grid;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mechanica.api.network.Face;
import com.mechanica.electrical.ElectricalLoad;
import com.mechanica.electrical.generator.LimitedOutput;
import com.mechanica.electrical.storage.BatteryPolicy;
import com.mechanica.physics.electrical.SourceModel;
import com.mechanica.structures.selection.GridPos;
import java.util.EnumSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Tipos de cabo, cabos aereos entre postes, fonte limitada (vento e sol) e a ordem da central de baterias. */
class RenewableGridTest {
    private static final double TICK = 0.05;
    private static final Set<Face> ALL = EnumSet.allOf(Face.class);
    private static final Set<Face> ROW = Set.of(Face.WEST, Face.EAST);

    private static GridPos at(int x) {
        return new GridPos(x, 0, 0);
    }

    private static WireGrid line(CableGrade grade, int length, double loadOhms) {
        WireGrid g = new WireGrid(2000);
        g.add(at(0), WirePart.terminal(ALL));
        g.setSource(at(0), new SourceModel(120.0, 0.001));
        for (int x = 1; x <= length; x++) {
            g.add(at(x), WirePart.cable(ROW, grade));
        }
        g.add(at(length + 1), WirePart.terminal(ALL));
        g.setLoad(at(length + 1), ElectricalLoad.resistive(loadOhms));
        return g;
    }

    @Test
    void highVoltageLineLosesLessThanThinWire() {
        WireGrid thin = line(CableGrade.THIN, 100, 4.0);
        WireGrid hv = line(CableGrade.HIGH_VOLTAGE, 100, 4.0);
        WireGrid copper = line(CableGrade.COPPER, 100, 4.0);
        thin.advance(TICK);
        hv.advance(TICK);
        copper.advance(TICK);
        double vThin = thin.volts(at(101));
        double vHv = hv.volts(at(101));
        double vCu = copper.volts(at(101));
        assertTrue(vThin < vCu && vCu < vHv, "fino < cobre < alta: " + vThin + " " + vCu + " " + vHv);
        // 100 blocos de fino: 0,9 ohm em serie com 4 ohm
        assertEquals(120.0 * 4.0 / (4.0 + 0.9 + 0.001 * 3), vThin, 0.2);
    }

    @Test
    void thinWireMeltsWhereCopperHolds() {
        WireGrid thin = line(CableGrade.THIN, 5, 1.0); // ~110 A
        WireGrid copper = line(CableGrade.COPPER, 5, 1.0);
        int meltedThin = 0;
        int meltedCu = 0;
        for (int i = 0; i < 200; i++) {
            meltedThin += thin.advance(TICK).size();
            meltedCu += copper.advance(TICK).size();
        }
        assertTrue(meltedThin > 0, "o fino derrete com 110 A");
        assertEquals(0, meltedCu, "o cobre aguenta");
    }

    @Test
    void aerialSpanCarriesPowerBetweenPoles() {
        WireGrid g = new WireGrid(100);
        g.add(at(0), WirePart.terminal(ALL));
        g.setSource(at(0), new SourceModel(120.0, 0.001));
        GridPos far = new GridPos(30, 5, 0);
        g.add(far, WirePart.terminal(ALL));
        g.setLoad(far, ElectricalLoad.resistive(12.0));
        g.advance(TICK);
        assertEquals(0.0, g.volts(far), 1.0e-9, "sem cabo, sem luz");
        WireGrid.Span span = new WireGrid.Span(far, at(0));
        g.addSpan(span, 31.0, CableGrade.AERIAL);
        g.advance(TICK);
        assertEquals(120.0 * 12.0 / (12.0 + 31.0 * 0.0015 + 0.002 + 0.001), g.volts(far), 0.05);
        assertEquals(10.0, g.spanAmperes(span), 0.1);
        g.removeSpan(span);
        g.advance(TICK);
        assertEquals(0.0, g.volts(far), 1.0e-9);
    }

    @Test
    void overloadedSpanSnaps() {
        WireGrid g = new WireGrid(100);
        g.add(at(0), WirePart.terminal(ALL));
        g.setSource(at(0), new SourceModel(120.0, 0.001));
        g.add(at(20), WirePart.terminal(ALL));
        g.setLoad(at(20), ElectricalLoad.resistive(0.2)); // ~500 A
        WireGrid.Span span = new WireGrid.Span(at(0), at(20));
        g.addSpan(span, 20.0, CableGrade.AERIAL);
        boolean snapped = false;
        for (int i = 0; i < 400 && !snapped; i++) {
            g.advance(TICK);
            snapped = g.snappedSpans().contains(span);
        }
        assertTrue(snapped, "arrebentou de tanto esquentar");
        g.advance(TICK);
        assertEquals(0.0, g.volts(at(20)), 1.0e-9);
    }

    /** Um painel de 250 W numa carga que pede 2 kW: entrega os 250 W e a tensao cede. */
    @Test
    void limitedSourceNeverGivesMoreThanItHas() {
        WireGrid g = new WireGrid(100);
        LimitedOutput out = new LimitedOutput();
        g.add(at(0), WirePart.terminal(ALL));
        g.add(at(1), WirePart.terminal(ALL));
        g.setLoad(at(1), ElectricalLoad.resistive(7.2)); // 2 kW a 120 V
        for (int i = 0; i < 200; i++) {
            if (out.update(250.0, g.volts(at(0)), g.amperes(at(0)))) {
                g.setSource(at(0), out.source());
            }
            g.advance(TICK);
        }
        double watts = g.volts(at(0)) * g.amperes(at(0));
        assertTrue(watts <= 260.0 && watts > 200.0, "entregou " + watts + " W");
        // carga pequena: tensao firme e so o que ela pede
        g.setLoad(at(1), ElectricalLoad.resistive(144.0)); // 100 W
        for (int i = 0; i < 200; i++) {
            if (out.update(250.0, g.volts(at(0)), g.amperes(at(0)))) {
                g.setSource(at(0), out.source());
            }
            g.advance(TICK);
        }
        assertTrue(g.volts(at(1)) > 115.0, "tensao firme: " + g.volts(at(1)));
        assertTrue(g.volts(at(1)) * g.amperes(at(0)) < 120.0, "so o que a carga pede");
        assertTrue(!out.update(0.0, g.volts(at(0)), g.amperes(at(0))) || out.source() == null);
        assertEquals(null, out.source(), "sem sol, fora da rede");
    }

    @Test
    void policyKeepsTheReserve() {
        BatteryPolicy p = new BatteryPolicy(BatteryPolicy.Mode.AUTO, 0.3);
        assertTrue(p.mayDischarge(0.5));
        assertTrue(!p.mayDischarge(0.3), "na reserva para de entregar");
        assertTrue(p.mayCharge(0.3));
        assertTrue(!p.with(BatteryPolicy.Mode.CHARGE).mayDischarge(0.9));
        assertTrue(!p.with(BatteryPolicy.Mode.DISCHARGE).mayCharge(0.1));
        assertTrue(!p.with(BatteryPolicy.Mode.OFF).mayCharge(0.1) && !p.with(BatteryPolicy.Mode.OFF).mayDischarge(0.9));
        assertEquals(0.9, p.withReserve(5.0).reserve(), 1.0e-12);
    }
}

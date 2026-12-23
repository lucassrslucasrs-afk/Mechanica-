package com.mechanica.industrial;

import static org.junit.jupiter.api.Assertions.*;

import com.mechanica.api.machine.MachineState;
import com.mechanica.industrial.machine.MachineIssue;
import com.mechanica.industrial.production.*;
import com.mechanica.industrial.production.ItemLedger.Totals;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ProductionTest {
    @Test
    void everyIssueHasAnActivity() {
        for (MachineIssue.Kind k : MachineIssue.Kind.values()) {
            MachineIssue issue = new MachineIssue(k, MachineState.IDLE, null);
            assertTrue(Activity.of(MachineState.IDLE, issue) != Activity.WORKING, k.name());
        }
        assertEquals(Activity.WORKING, Activity.of(MachineState.OVERLOADED, null));
        assertEquals(Activity.OFF, Activity.of(MachineState.OFF, MachineIssue.of(MachineIssue.Kind.SWITCHED_OFF)));
        assertEquals(Activity.UNPOWERED, Activity.of(MachineState.IDLE, MachineIssue.of(MachineIssue.Kind.LOW_POWER)));
    }

    @Test
    void meterForgetsTheOldSamples() {
        ActivityMeter m = new ActivityMeter(4);
        assertEquals(0.0, m.share(Activity.WORKING), 0.0);
        m.add(Activity.BROKEN);
        assertEquals(1.0, m.share(Activity.BROKEN), 0.0);
        m.add(Activity.WORKING);
        m.add(Activity.WORKING);
        m.add(Activity.STARVED);
        assertEquals(0.5, m.share(Activity.WORKING), 0.0);
        m.add(Activity.WORKING);
        assertEquals(0.0, m.share(Activity.BROKEN), 0.0);
        assertEquals(0.75, m.share(Activity.WORKING), 0.0);
    }

    @Test
    void ledgerSeparatesTotalsFromTheRecentRate() {
        ItemLedger<String> l = new ItemLedger<>(4, 10);
        l.consumed("carvao", 5);
        assertEquals(0.0, l.consumedPerMinute("carvao"), 0.0); // ainda nao ha periodo completo
        l.nextPeriod();
        assertEquals(30.0, l.consumedPerMinute("carvao"), 1e-9);
        for (int i = 0; i < 3; i++) {
            l.consumed("carvao", 2);
            l.produced("aco", 1);
            l.nextPeriod();
        }
        assertEquals(12.0, l.consumedPerMinute("carvao"), 1e-9); // os 5 ja sairam da janela
        assertEquals(new Totals(11, 0), l.totals("carvao"));
        assertEquals(6.0, l.producedPerMinute("aco"), 1e-9);
        assertEquals(2.0, l.minutesLeft("carvao", 24), 1e-9);
        assertEquals(Double.POSITIVE_INFINITY, l.minutesLeft("aco", 5), 0.0);
        for (int i = 0; i < 5; i++) {
            l.nextPeriod();
        }
        assertEquals(0.0, l.consumedPerMinute("carvao"), 0.0);
        l.restore("ouro", new Totals(3, 4));
        assertEquals(Set.of("carvao", "aco", "ouro"), l.items());
        assertThrows(IllegalArgumentException.class, () -> new Totals(-1, 0));
    }

    @Test
    void ledgerHasALimit() {
        ItemLedger<Integer> l = new ItemLedger<>(2, 1);
        for (int i = 0; i < 1000; i++) {
            l.produced(i, 1);
        }
        assertEquals(ItemLedger.MAX_ITEMS, l.items().size());
        assertEquals(new Totals(0, 0), l.totals(999));
    }

    private static MachineGroup<String> group(String type, double jobs, Activity... window) {
        ActivityMeter m = new ActivityMeter(window.length);
        for (Activity a : window) {
            m.add(a);
        }
        return MachineGroup.of(type, List.of(new MachineGroup.Sample(window[window.length - 1], m, jobs)));
    }

    @Test
    void capacityComesFromTheBusyTime() {
        ActivityMeter half = new ActivityMeter(2);
        half.add(Activity.WORKING);
        half.add(Activity.STARVED);
        MachineGroup<String> g = MachineGroup.of("prensa", List.of(new MachineGroup.Sample(Activity.WORKING, half, 3),
                new MachineGroup.Sample(Activity.STARVED, half, Double.NaN)));
        assertEquals(1, g.working());
        assertEquals(6.0, g.capacityPerMinute(), 1e-9);
        assertTrue(Double.isNaN(group("motor", 0, Activity.WORKING).capacityPerMinute()));
    }

    @Test
    void diagnosisFindsWhatHoldsTheLine() {
        Activity w = Activity.WORKING;
        Activity s = Activity.STARVED;
        // a serra trabalha sem parar e a montadora espera por ela
        List<Diagnosis.Finding<String>> found = Diagnosis.of(List.of(group("montadora", 2, w, s, s, s), group("serra", 4, w, w, w, w)));
        assertEquals(List.of(Diagnosis.Kind.AT_CAPACITY, Diagnosis.Kind.STARVED), found.stream().map(Diagnosis.Finding::kind).toList());
        assertEquals("serra", found.get(0).type());
        // sem ninguem esperando, trabalhar sem parar nao e problema; linha parada de proposito tambem nao
        assertEquals(List.of(), Diagnosis.of(List.of(group("serra", 4, w, w), group("torno", 0, s, s), group("prensa", 0, Activity.OFF))));
        found = Diagnosis.of(List.of(group("motor", 0, Activity.UNPOWERED, w), group("forno", 0, Activity.BROKEN, Activity.BROKEN)));
        assertEquals("forno", found.get(0).type());
        assertEquals(2, found.size());
        assertEquals(new ArrayList<>(), Diagnosis.of(List.<MachineGroup<String>>of()));
        assertThrows(IllegalArgumentException.class, () -> MachineGroup.of("x", List.of()));
        assertEquals(0.0, new MachineGroup<>("x", 1, 0, Map.of(), 0).share(w), 0.0);
    }
}

package com.mechanica.automation;

import static org.junit.jupiter.api.Assertions.*;

import com.mechanica.api.network.Face;
import com.mechanica.api.sensor.Quantity;
import com.mechanica.automation.program.*;
import com.mechanica.automation.program.ProgramException.Kind;
import com.mechanica.automation.sensor.QuantityFormat;
import com.mechanica.data.DataCorruptionException;
import com.mechanica.mechanical.NodeSpec;
import com.mechanica.mechanical.grid.ShaftGrid;
import com.mechanica.mechanical.grid.Transmission;
import com.mechanica.physics.power.LoadProfile;
import com.mechanica.physics.power.TorqueSource;
import com.mechanica.physics.rotation.Rotation;
import com.mechanica.structures.selection.GridPos;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ProgramTest {
    private static final InputPort NORTH = new InputPort(Face.NORTH, null);
    private static final InputPort SOUTH = new InputPort(Face.SOUTH, null);
    private static final InputPort HEAT = new InputPort(Face.WEST, Quantity.TEMPERATURE);
    private static final OutputPort EAST = new OutputPort(Face.EAST, false);
    private static final OutputPort DRIVE = new OutputPort(Face.UP, true);

    private static final class World implements ProgramRun.Ports {
        final Map<InputPort, Double> values = new HashMap<>(Map.of(NORTH, 0.0, SOUTH, 0.0, HEAT, 20.0));
        final Set<OutputPort> gone = new HashSet<>();

        World set(InputPort p, double v) {
            values.put(p, v);
            return this;
        }

        @Override
        public double read(InputPort p) {
            return values.getOrDefault(p, Double.NaN);
        }

        @Override
        public boolean exists(OutputPort p) {
            return !gone.contains(p);
        }
    }

    private static ProgramRun run(String... lines) throws ProgramException {
        return ProgramRun.start(ProgramParser.parse(String.join("\n", lines)));
    }

    private static boolean test(String condition, double north, double south) throws ProgramException {
        return run("se " + condition + " entao leste = 15").tick(new World().set(NORTH, north).set(SOUTH, south)).get(EAST) > 0;
    }

    private static void refused(Kind kind, int line, String... lines) {
        ProgramException e = assertThrows(ProgramException.class, () -> ProgramParser.parse(String.join("\n", lines)));
        assertEquals(kind, e.kind(), e.getMessage());
        assertEquals(line, e.line(), e.getMessage());
    }

    @Test
    void conditionsFollowTheUsualPrecedence() throws ProgramException {
        assertTrue(test("norte", 1, 0));
        assertFalse(test("não norte", 1, 0));
        assertTrue(test("norte > 3 e sul < 2", 4, 1));
        assertFalse(test("norte > 3 e sul < 2", 4, 2));
        assertTrue(test("norte = 1 ou norte = 2 e sul = 9", 1, 0)); // e antes de ou
        assertFalse(test("(norte = 1 ou norte = 2) e sul = 9", 1, 0));
        assertTrue(test("nao (norte >= 5 ou sul != 0)", 4, 0));
        assertTrue(test("norte <= sul", 3, 3));
        assertTrue(test("norte > 0,5 e norte < 1.5", 1, 0));
        assertTrue(test("norte > -1", 0, 0));
    }

    @Test
    void englishWordsAndAccentsWork() throws ProgramException {
        ProgramRun r = run("STATE Idle:", "IF north AND NOT south THEN east = 7, go hot", "state hot", "East = north");
        World w = new World().set(NORTH, 3);
        assertEquals(7, r.tick(w).get(EAST), 0.0);
        assertEquals("hot", r.state());
        assertEquals(3, r.tick(w).get(EAST), 0.0);
        run("se oeste.pressão > 3 e oeste.vazão > 1: leste = 1");
    }

    @Test
    void outputsLastOnlyWhileARuleHoldsThem() throws ProgramException {
        ProgramRun r = run("leste = 3", "se norte entao leste = 9");
        World w = new World();
        assertEquals(3, r.tick(w).get(EAST), 0.0);
        assertEquals(9, r.tick(w.set(NORTH, 1)).get(EAST), 0.0);
        assertEquals(3, r.tick(w.set(NORTH, 0)).get(EAST), 0.0);
    }

    @Test
    void sequenceFollowsStatesAndTimes() throws ProgramException {
        ProgramRun r = run("estado parado", "se norte entao ir enchendo",
                "estado enchendo", "leste = 5", "se tempo >= 2 entao ir girando",
                "estado girando", "leste = 15", "se não norte entao ir parado");
        World w = new World();
        for (int i = 0; i < 100; i++) {
            assertEquals(0, r.tick(w).get(EAST), 0.0);
        }
        w.set(NORTH, 1);
        r.tick(w);
        int filling = 0;
        while (r.state().equals("enchendo")) {
            assertEquals(5, r.tick(w).get(EAST), 0.0);
            filling++;
        }
        assertEquals(41, filling); // 2 s, contando o tick da entrada
        assertEquals(15, r.tick(w).get(EAST), 0.0);
        r.tick(w.set(NORTH, 0));
        assertEquals("parado", r.state());
    }

    @Test
    void alwaysRulesWinAndAlarmsStayUntilAcknowledged() throws ProgramException {
        ProgramRun r = run("sempre", "se oeste.temperatura > 400 entao alarme quente", "se alarme entao cima.comando = 0, ir parado",
                "estado parado", "se norte e não alarme entao ir girando", "estado girando", "cima.comando = 200");
        World w = new World().set(NORTH, 1);
        r.tick(w);
        assertEquals(200, r.tick(w).get(DRIVE), 0.0);
        assertEquals(0, r.tick(w.set(HEAT, 450)).get(DRIVE), 0.0);
        assertEquals("parado", r.state());
        w.set(HEAT, 30);
        for (int i = 0; i < 50; i++) {
            assertEquals(0, r.tick(w).get(DRIVE), 0.0);
        }
        assertEquals(List.of("quente"), r.alarms());
        r.acknowledge();
        r.tick(w);
        assertEquals(200, r.tick(w).get(DRIVE), 0.0);
        r.acknowledge();
        r.tick(w.set(HEAT, 450)); // causa ainda presente: volta
        assertEquals(1, r.alarms().size());
    }

    @Test
    void missingPortTurnsEverythingOff() throws ProgramException {
        ProgramRun r = run("se não (oeste.temperatura > 400) entao leste = 15, cima.comando = 100");
        World w = new World();
        assertEquals(15, r.tick(w).get(EAST), 0.0);
        w.values.remove(HEAT);
        assertEquals(Map.of(EAST, 0.0, DRIVE, 0.0), r.tick(w)); // sem sensor, "nao esta quente" nao pode valer
        assertEquals(HEAT, r.missing());
        w.set(HEAT, 20);
        w.gone.add(DRIVE);
        assertEquals(0, r.tick(w).get(EAST), 0.0);
        assertEquals(DRIVE, r.missing());
        w.gone.clear();
        assertEquals(15, r.tick(w).get(EAST), 0.0);
        assertNull(r.missing());
        r.setRunning(false);
        assertEquals(0, r.tick(w).get(EAST), 0.0);
    }

    @Test
    void errorsPointToTheLine() {
        refused(Kind.EMPTY, 1, "", "# nada");
        refused(Kind.UNEXPECTED, 2, "leste = 1", "se norte leste = 1");
        refused(Kind.UNEXPECTED, 1, "leste = 1 2");
        refused(Kind.UNEXPECTED, 1, "se (norte entao leste = 1");
        refused(Kind.UNEXPECTED, 1, "leste.ligar = 1");
        refused(Kind.UNKNOWN_SIDE, 1, "direita = 1");
        refused(Kind.UNKNOWN_SIDE, 1, "leste = ");
        refused(Kind.UNKNOWN_READING, 1, "se norte.humor > 1 entao leste = 1");
        refused(Kind.UNKNOWN_STATE, 2, "estado a", "ir b");
        refused(Kind.REPEATED_STATE, 3, "estado a", "leste = 1", "estado A");
        refused(Kind.RESERVED_NAME, 1, "estado norte");
        refused(Kind.SIDE_IN_AND_OUT, 1, "se norte entao norte = 1");
        refused(Kind.TOO_DEEP, 1, "se " + "(".repeat(40) + "norte" + ")".repeat(40) + " entao leste = 1");
        refused(Kind.TOO_LONG, 65, "leste = 1\n".repeat(70));
        refused(Kind.TOO_LONG, 1, "#".repeat(5000));
    }

    @Test
    void garbageNeverEscapesTheParser() {
        String[] bits = {"se", "entao", "norte", "leste", ".", "rotacao", "=", ">", "(", ")", "nao", "e", "ou", "ir", "a", "estado", "\n", "1", "0,5",
                "-", "alarme", "sempre", "tempo", ",", ":", "comando", "\u00e7", "\ud83d\ude00", "#", "_9", "9_"};
        Random r = new Random(44);
        int valid = 0;
        for (int i = 0; i < 60_000; i++) {
            StringBuilder s = new StringBuilder();
            for (int k = r.nextInt(12); k >= 0; k--) {
                s.append(bits[r.nextInt(bits.length)]).append(r.nextInt(8) == 0 ? "" : " ");
            }
            try {
                ProgramRun run = ProgramRun.start(ProgramParser.parse(s.toString()));
                run.tick(new World());
                valid++;
            } catch (ProgramException expected) {
                assertTrue(expected.line() >= 1);
            }
        }
        assertTrue(valid > 10, "validos: " + valid);
    }

    @Test
    void savedRunContinues() throws ProgramException, DataCorruptionException {
        ProgramRun r = run("estado a", "se tempo > 1 entao ir b, alarme x", "estado b", "se tempo > 1 entao ir a", "leste = 4");
        World w = new World();
        ProgramRun copy = r;
        for (int i = 0; i < 200; i++) {
            copy = ProgramRun.fromStored(copy.program(), copy.isRunning(), copy.state(), copy.ticks(), copy.alarms());
            assertEquals(r.tick(w), copy.tick(w));
            assertEquals(r.state(), copy.state());
            assertEquals(r.alarms(), copy.alarms());
        }
        assertThrows(DataCorruptionException.class, () -> ProgramRun.fromStored(r.program(), true, "c", 0, List.of()));
        assertThrows(DataCorruptionException.class, () -> ProgramRun.fromStored(r.program(), true, "a", -1, List.of()));
    }

    @Test
    void friendlyUnitsGoBothWays() {
        assertEquals(100.0, QuantityFormat.friendly(Quantity.TEMPERATURE, 373.15), 1e-9);
        for (Quantity q : Quantity.values()) {
            assertEquals(12.5, QuantityFormat.friendly(q, QuantityFormat.fromFriendly(q, 12.5)), 1e-9);
        }
        assertEquals(0.5, QuantityFormat.fromFriendly(Quantity.POSITION, 50), 1e-12);
    }

    /** Todo exemplo da documentacao tem de ser aceito. */
    @Test
    void documentedExamplesAreValid() throws Exception {
        String doc = Files.readString(Path.of("docs/modulo-44-controladores.md"));
        String[] parts = doc.split("```programa\\R");
        assertTrue(parts.length > 3);
        for (int i = 1; i < parts.length; i++) {
            ProgramParser.parse(parts[i].substring(0, parts[i].indexOf("```")));
        }
    }

    /** O primeiro exemplo da documentacao numa rede de eixos: embala solto, engata uma vez e avisa se nao pegar. */
    @Test
    void documentedStartWorksOnTheShaftGrid() throws Exception {
        String doc = Files.readString(Path.of("docs/modulo-44-controladores.md"));
        String text = doc.split("```programa\\R")[2].split("```")[0];
        for (boolean fuel : new boolean[] {true, false}) {
            GridPos engine = new GridPos(0, 0, 0);
            GridPos clutch = new GridPos(1, 0, 0);
            GridPos load = new GridPos(2, 0, 0);
            ShaftGrid grid = new ShaftGrid(5);
            grid.add(engine, NodeSpec.source(new TorqueSource(2000, 30, 1000, 0.3, 50_000), 0, 1).withInertia(20), Set.of(Face.EAST));
            grid.add(clutch, NodeSpec.passive().withInertia(4), Set.of(Face.WEST, Face.EAST));
            grid.add(load, NodeSpec.load(new LoadProfile(150, 5, 0)).withInertia(60), Set.of(Face.WEST));
            ProgramRun r = ProgramRun.start(ProgramParser.parse(text));
            InputPort speed = new InputPort(Face.WEST, Quantity.ROTATION_SPEED);
            World w = new World().set(NORTH, 15);
            Set<String> seen = new HashSet<>();
            for (int i = 0; i < 1000; i++) {
                w.set(speed, Rotation.radPerSecondToRpm(grid.state(engine).omega()));
                Map<OutputPort, Double> out = r.tick(w);
                grid.setInputPower(engine, fuel && out.get(DRIVE) > 0 ? 50_000 : 0);
                grid.setTransmission(clutch, Face.EAST, out.get(new OutputPort(Face.SOUTH, false)) > 0 ? Transmission.RELEASED : Transmission.DIRECT);
                grid.advance(0.05);
                seen.add(r.state());
            }
            assertEquals(fuel ? "trabalho" : "parado", r.state());
            assertEquals(fuel, seen.contains("trabalho"));
            assertEquals(fuel ? List.of() : List.of("partida_lenta"), r.alarms());
            assertEquals(fuel, Rotation.radPerSecondToRpm(grid.state(load).omega()) > 150);
        }
    }
}

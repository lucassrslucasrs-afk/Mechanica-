package com.mechanica.security;

import static org.junit.jupiter.api.Assertions.*;

import com.mechanica.automation.actuator.MachineDrive;
import com.mechanica.automation.logic.LogicModule;
import com.mechanica.automation.program.Program;
import com.mechanica.automation.program.ProgramException;
import com.mechanica.automation.program.ProgramParser;
import com.mechanica.automation.program.ProgramRun;
import com.mechanica.automation.sensor.SensorSettings;
import com.mechanica.data.DataCorruptionException;
import com.mechanica.fluid.FluidContents;
import com.mechanica.industrial.machine.MachineStatus;
import com.mechanica.materials.wear.WearState;
import com.mechanica.physics.body.BodyState;
import com.mechanica.storage.bulk.BulkStore;
import com.mechanica.structures.sync.DataParts;
import com.mechanica.structures.vehicle.PilotKeys;
import com.mechanica.thermal.ThermalSnapshot;
import com.mechanica.thermal.combustion.FireboxState;
import com.mechanica.thermal.steam.VesselState;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.RecordComponent;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

/** Tudo o que vem do disco ou da rede pode ser qualquer coisa: ou vira um estado valido, ou e recusado com o erro proprio. */
class HostileDataTest {
    private static final int ROUNDS = 20_000;
    private static final double[] DOUBLES = {0, 1, -1, 0.5, 1e-300, 293, 1e6, 1e30, -1e30, Double.MAX_VALUE, Double.MIN_VALUE, Double.NaN, Double.POSITIVE_INFINITY,
            Double.NEGATIVE_INFINITY, -0.0};
    private static final long[] LONGS = {0, 1, -1, 7, 64, 4096, Integer.MAX_VALUE, Integer.MIN_VALUE, Long.MAX_VALUE, Long.MIN_VALUE};
    private static final String[] STRINGS = {"", " ", "COAL", "coal", "AND", "ON", "RPM", "TEMPERATURE", "ANALOG", "start", "\u0000", "../../x", "\uD800", "x".repeat(5000)};

    private final Random random = new Random(57);

    private Object value(Class<?> type) throws ReflectiveOperationException {
        if (type == double.class) {
            return DOUBLES[random.nextInt(DOUBLES.length)];
        }
        if (type == long.class) {
            return LONGS[random.nextInt(LONGS.length)];
        }
        if (type == int.class) {
            return (int) LONGS[random.nextInt(LONGS.length)];
        }
        if (type == boolean.class) {
            return random.nextBoolean();
        }
        if (type == String.class) {
            return STRINGS[random.nextInt(STRINGS.length)];
        }
        if (type == double[].class) {
            return random.doubles(random.nextInt(3) == 0 ? random.nextInt(20) : BodyState.VALUES).map(d -> DOUBLES[(int) (d * DOUBLES.length)]).toArray();
        }
        if (type == List.class) {
            return List.of(STRINGS[random.nextInt(STRINGS.length)]);
        }
        if (type == WearState.class) {
            return WearState.NEW_COMPONENT;
        }
        if (type == LogicModule.Memory.class) {
            return new LogicModule.Memory(random.nextBoolean(), (Integer) value(int.class), random.nextBoolean());
        }
        throw new IllegalStateException("tipo sem gerador: " + type);
    }

    /** Nenhum numero impossivel passa para dentro da simulacao. */
    private static void requireFinite(Object state) throws ReflectiveOperationException {
        if (!state.getClass().isRecord()) {
            return;
        }
        for (RecordComponent c : state.getClass().getRecordComponents()) {
            if (c.getType() == double.class) {
                Method get = c.getAccessor();
                get.setAccessible(true);
                assertTrue(Double.isFinite((Double) get.invoke(state)), state.toString());
            }
        }
    }

    @Test
    void storedStatesAreValidOrRefused() throws ReflectiveOperationException, ProgramException {
        Program program = ProgramParser.parse(PROGRAM);
        for (Class<?> type : List.of(WearState.class, SensorSettings.class, ProgramRun.class, MachineDrive.class, LogicModule.class, BodyState.class, FluidContents.class,
                MachineStatus.class, FireboxState.class, ThermalSnapshot.class, VesselState.class)) {
            Method load = Arrays.stream(type.getDeclaredMethods()).filter(m -> m.getName().equals("fromStored")).findFirst().orElseThrow();
            int refused = 0;
            for (int i = 0; i < ROUNDS; i++) {
                Object[] args = new Object[load.getParameterCount()];
                for (int a = 0; a < args.length; a++) {
                    args[a] = load.getParameterTypes()[a] == Program.class ? program : value(load.getParameterTypes()[a]);
                }
                try {
                    requireFinite(load.invoke(null, args));
                } catch (InvocationTargetException e) {
                    assertTrue(e.getCause() instanceof DataCorruptionException, type.getSimpleName() + Arrays.toString(args) + ": " + e.getCause());
                    refused++;
                }
            }
            assertTrue(refused > 0, type.getSimpleName() + " aceita tudo");
        }
    }

    private static final String PROGRAM = """
            estado parado
            se norte e nao alarme entao ir partida
            estado partida
            cima.comando = 100, sul = 15
            se tempo > 30 entao alarme lenta, ir parado
            sempre
            se nao (norte ou oeste.temperatura > 90) entao ir parado
            """;

    /** O texto vem de um livro escrito por um jogador. */
    @Test
    void anyBookEitherParsesOrIsRefused() {
        String symbols = PROGRAM + " ()<>=!&|+-*/%\n\t\"'0123456789.eE_\u0000";
        for (int i = 0; i < ROUNDS; i++) {
            StringBuilder text = new StringBuilder(random.nextBoolean() ? PROGRAM : "");
            int edits = 1 + random.nextInt(30);
            for (int k = 0; k < edits; k++) {
                text.insert(random.nextInt(text.length() + 1), symbols.charAt(random.nextInt(symbols.length())));
            }
            try {
                ProgramParser.parse(text.toString());
            } catch (ProgramException e) {
                assertFalse(e.getMessage() == null);
            }
        }
        assertThrows(ProgramException.class, () -> ProgramParser.parse("(".repeat(ProgramParser.MAX_CHARACTERS)));
        assertThrows(ProgramException.class, () -> ProgramParser.parse("x".repeat(10_000_000)));
    }

    /** Partes de estrutura em qualquer ordem, com indices e tamanhos inventados. */
    @Test
    void networkPartsNeverOverflow() {
        DataParts parts = new DataParts();
        for (int i = 0; i < ROUNDS; i++) {
            try {
                parts.accept(new DataParts.Part(random.nextInt(80) - 8, random.nextInt(80) - 8, new byte[random.nextInt(4)]));
            } catch (DataCorruptionException e) {
                assertFalse(e.getMessage() == null);
            }
        }
        PilotKeys keys = new PilotKeys(Integer.MIN_VALUE, Integer.MAX_VALUE, 0);
        assertEquals(new PilotKeys(-1, 1, 0), keys);
    }

    /** Entradas e saidas quaisquer: o total guardado e sempre o que entrou menos o que saiu. */
    @Test
    void bulkStorageNeitherCreatesNorLosesItems() {
        BulkStore<String> store = new BulkStore<>(String::equals);
        long balance = 0;
        for (int i = 0; i < 200_000; i++) {
            String type = random.nextInt(4) == 0 ? "b" : "a";
            long amount = LONGS[random.nextInt(LONGS.length)];
            long capacity = random.nextInt(5000);
            try {
                balance += random.nextBoolean() ? store.insert(type, amount, capacity) : -store.extract(amount);
            } catch (IllegalArgumentException negative) {
                assertTrue(amount < 0);
            }
            assertEquals(balance, store.count());
            assertTrue(balance >= 0 && balance < 5000);
            if (random.nextInt(50) == 0) {
                store.setLocked(random.nextBoolean());
            }
        }
    }
}

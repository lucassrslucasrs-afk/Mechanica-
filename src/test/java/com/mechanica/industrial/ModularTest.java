package com.mechanica.industrial;

import static org.junit.jupiter.api.Assertions.*;

import com.mechanica.api.machine.MachineState;
import com.mechanica.api.network.Face;
import com.mechanica.industrial.engine.EngineSpec;
import com.mechanica.industrial.engine.FuelEngine;
import com.mechanica.industrial.machine.*;
import com.mechanica.industrial.modular.*;
import com.mechanica.industrial.modular.ModularLayout.Cell;
import com.mechanica.industrial.modular.ModularLayout.Problem;
import com.mechanica.industrial.processing.ProcessKind;
import com.mechanica.mechanical.NodeSpec;
import com.mechanica.mechanical.grid.ShaftGrid;
import com.mechanica.physics.power.LoadProfile;
import com.mechanica.structures.selection.GridPos;
import com.mechanica.thermal.combustion.*;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ModularTest {
    private static final GridPos CORE = new GridPos(0, 0, 0);

    private static ModularLayout scan(ModularBlueprint b, Map<GridPos, Cell> world) {
        return ModularLayout.scan(b, CORE, p -> Optional.ofNullable(world.get(p))).orElseThrow();
    }

    /** Estruturas em fila para o leste; os demais modulos em cima, embaixo e ao lado delas. */
    private static Map<GridPos, Cell> build(int casings, ModuleKind... modules) {
        Map<GridPos, Cell> w = new HashMap<>();
        for (int i = 1; i <= casings; i++) {
            w.put(new GridPos(i, 0, 0), new Cell(ModuleKind.CASING));
        }
        int n = 0;
        for (int i = 1; i <= casings; i++) {
            for (int[] d : new int[][] {{0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}}) {
                if (n < modules.length) {
                    w.put(new GridPos(i + d[0], d[1], d[2]), new Cell(modules[n++]));
                }
            }
        }
        assertEquals(modules.length, n);
        return w;
    }

    private static ModuleKind[] repeat(Map<ModuleKind, Integer> counts) {
        return counts.entrySet().stream().sorted(Map.Entry.comparingByKey()).flatMap(e -> java.util.Collections.nCopies(e.getValue(), e.getKey()).stream()).toArray(ModuleKind[]::new);
    }

    private static ModularLayout engine(int casings, int burners, int turbines, int bearings, int cooling) {
        return scan(ModularBlueprint.ENGINE, build(casings, repeat(Map.of(ModuleKind.BURNER, burners, ModuleKind.TURBINE, turbines,
                ModuleKind.BEARING, bearings, ModuleKind.COOLING, cooling))));
    }

    private static List<Problem.Kind> kinds(ModularLayout l) {
        return l.problems().stream().map(Problem::kind).toList();
    }

    // ---------- estrutura ----------

    @Test
    void anyShapeWorksAndProblemsAreNamed() {
        assertTrue(engine(2, 1, 1, 1, 0).valid(), "" + engine(2, 1, 1, 1, 0));
        ModularLayout none = scan(ModularBlueprint.ENGINE, Map.of());
        assertEquals(4, none.problems().size()); // estrutura, queimador, turbina e mancal
        assertEquals(none, ModularLayout.empty(ModularBlueprint.ENGINE));
        assertEquals(List.of(Problem.Kind.MISSING), kinds(engine(2, 1, 0, 1, 0)));
        assertEquals(ModuleKind.TURBINE, engine(2, 1, 0, 1, 0).problems().get(0).module());
        assertEquals(List.of(Problem.Kind.OVERLOADED_FRAME), kinds(engine(2, 2, 3, 2, 1)));
        Map<GridPos, Cell> w = build(2, ModuleKind.BURNER, ModuleKind.TURBINE, ModuleKind.BEARING, ModuleKind.DRIVE);
        assertEquals(List.of(Problem.Kind.INCOMPATIBLE), kinds(scan(ModularBlueprint.ENGINE, w)));
    }

    @Test
    void modulesMustTouchTheFrameAndControllersDoNotShare() {
        Map<GridPos, Cell> w = build(2, ModuleKind.BURNER, ModuleKind.TURBINE, ModuleKind.BEARING);
        w.put(new GridPos(1, 2, 0), new Cell(ModuleKind.COOLING)); // em cima do queimador, sem estrutura
        assertEquals(List.of(Problem.Kind.UNSUPPORTED), kinds(scan(ModularBlueprint.ENGINE, w)));
        w.remove(new GridPos(1, 2, 0));
        w.put(new GridPos(3, 0, 0), Cell.CONTROLLER);
        w.put(new GridPos(4, 0, 0), new Cell(ModuleKind.CASING));
        ModularLayout two = scan(ModularBlueprint.ENGINE, w);
        assertEquals(List.of(Problem.Kind.SECOND_CONTROLLER), kinds(two));
        assertEquals(2, two.count(ModuleKind.CASING));
        w.remove(new GridPos(3, 0, 0));
        assertTrue(scan(ModularBlueprint.ENGINE, w).valid()); // separado: nao conta
    }

    @Test
    void sizeIsLimitedAndUnloadedPartsKeepTheOldResult() {
        ModularLayout huge = ModularLayout.scan(ModularBlueprint.ENGINE, CORE, p -> Optional.of(new Cell(ModuleKind.CASING))).orElseThrow();
        assertTrue(kinds(huge).contains(Problem.Kind.TOO_LARGE));
        assertEquals(ModularLayout.MAX_MODULES, huge.count(ModuleKind.CASING));
        assertTrue(ModularLayout.scan(ModularBlueprint.ENGINE, CORE, p -> p.x() > 0 ? null : Optional.empty()).isEmpty());
    }

    // ---------- desempenho ----------

    @Test
    void theWeakestPartLimitsTheEngine() {
        double small = watts(engine(2, 1, 1, 1, 0));
        assertTrue(small > 1.9 * watts(EngineSpec.STANDARD), "" + small);
        // turbina a mais melhora o rendimento
        assertTrue(ModularPerformance.engine(engine(2, 1, 2, 1, 0)).torque().efficiency() > ModularPerformance.engine(engine(2, 1, 1, 1, 0)).torque().efficiency());
        assertEquals(40_000, watts(engine(3, 4, 1, 2, 0)), 1); // uma turbina so
        assertEquals(45_000, watts(engine(4, 4, 6, 1, 0)), 1); // um mancal so
        double big = watts(engine(6, 4, 6, 4, 4));
        assertTrue(big > 120_000 && big < 200_000, "" + big);
        assertThrows(IllegalArgumentException.class, () -> ModularPerformance.engine(engine(2, 1, 0, 1, 0)));
    }

    private static double watts(ModularLayout l) {
        return watts(ModularPerformance.engine(l));
    }

    private static double watts(EngineSpec s) {
        return s.torque().ratedInputPower() * s.torque().efficiency();
    }

    private static FuelSupply coal() {
        return new FuelSupply() {
            @Override
            public Optional<FuelSpec> peek() {
                return Optional.of(new FuelSpec(FuelKind.COAL, 4e6));
            }

            @Override
            public void take() {}
        };
    }

    /** Roda o motor a plena carga por um tempo; retorna a temperatura final, ou infinito se ele parou por calor. */
    private static double run(ModularLayout l, double hours) {
        EngineSpec spec = ModularPerformance.engine(l);
        FuelEngine e = new FuelEngine(new Machine(ModularPerformance.engineMachine(l), MachineStatus.fresh(293)), spec, FireboxState.EMPTY);
        ShaftGrid g = new ShaftGrid(4);
        GridPos load = new GridPos(1, 0, 0);
        g.add(CORE, NodeSpec.source(spec.torque(), spec.torque().ratedInputPower(), 1).withInertia(ModularPerformance.engineInertia(l)), Set.of(Face.EAST));
        g.add(load, NodeSpec.load(new LoadProfile(0.98 * spec.torque().ratedTorque(), 0, 0)).withInertia(10), Set.of(Face.WEST));
        for (int i = 0; i < hours * 72_000; i++) {
            FuelEngine.Step s = e.tick(MachineEnvironment.simple(293, 1), coal(), g.state(CORE), 0.05);
            if (s.state() == MachineState.OVERHEATED) {
                return Double.POSITIVE_INFINITY;
            }
            g.advance(0.05);
        }
        assertTrue(-g.state(load).powerWatts() > 0.9 * watts(spec), "" + g.state(load));
        return e.machine().kelvin();
    }

    @Test
    void bigEnginesNeedCooling() {
        assertTrue(run(engine(2, 1, 1, 1, 0), 3) < 500);
        assertEquals(Double.POSITIVE_INFINITY, run(engine(6, 4, 6, 4, 0), 3), 0);
        assertTrue(run(engine(6, 4, 6, 4, 2), 3) < 500);
    }

    @Test
    void processorsScaleKeepingTheMaterialLimits() {
        ModularLayout one = processor(2, 1, 1);
        ModularLayout eight = processor(4, 8, 1);
        for (ProcessKind k : ProcessKind.values()) {
            MachineSpec s = ModularPerformance.processor(k, eight);
            assertEquals(8 * k.spec().ratedWatts(), s.ratedWatts(), 1e-6);
            assertEquals(k.spec().strengthPascals(), s.strengthPascals(), 0);
            assertEquals(k.spec().ratedWatts(), ModularPerformance.processor(k, one).ratedWatts(), 1e-6);
        }
        assertEquals(1, ModularPerformance.energyFactor(one), 0);
        assertEquals(0.8, ModularPerformance.energyFactor(eight), 1e-9);
        assertTrue(ModularPerformance.processorScale(ProcessKind.CRUSHER, processor(8, 20, 1)) < 10); // o mancal limita
        assertEquals(20, ModularPerformance.processorScale(ProcessKind.CRUSHER, processor(8, 20, 3)), 1e-9);
        assertFalse(scan(ModularBlueprint.PROCESSOR, build(2, ModuleKind.BURNER, ModuleKind.DRIVE, ModuleKind.BEARING)).valid());
    }

    private static ModularLayout processor(int casings, int drives, int bearings) {
        ModularLayout l = scan(ModularBlueprint.PROCESSOR, build(casings, repeat(Map.of(ModuleKind.DRIVE, drives, ModuleKind.BEARING, bearings))));
        assertTrue(l.valid(), "" + l);
        return l;
    }
}

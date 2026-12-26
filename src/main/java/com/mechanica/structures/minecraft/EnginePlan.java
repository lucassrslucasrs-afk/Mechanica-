package com.mechanica.structures.minecraft;

import com.mechanica.registry.ModItems;
import com.mechanica.structures.vehicle.EngineSize;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** O que se encaixa em cada bloco de motor, na ordem da montagem. */
public enum EnginePlan {
    BASIC(EngineSize.ASSEMBLED, 40_000.0, ModItems.ENGINE_PISTON, 1,
            new Step(ModItems.CRANKSHAFT, 1, 12.0), new Step(ModItems.ENGINE_PISTON, 1, 4.0), new Step(ModItems.ENGINE_PISTON, 1, 4.0), new Step(ModItems.FUEL_FEEDER, 1, 8.0),
            new Step(ModItems.IGNITER, 1, 7.0)),
    V_BLOCK(EngineSize.V_BLOCK, 130_000.0, ModItems.ENGINE_PISTON, 2,
            new Step(ModItems.HEAVY_CRANKSHAFT, 1, 40.0), new Step(ModItems.ENGINE_PISTON, 2, 8.0), new Step(ModItems.ENGINE_PISTON, 2, 8.0), new Step(ModItems.WATER_PUMP, 1, 14.0),
            new Step(ModItems.FUEL_FEEDER, 1, 8.0), new Step(ModItems.IGNITER, 1, 7.0)),
    INDUSTRIAL(EngineSize.INDUSTRIAL, 400_000.0, ModItems.REINFORCED_PISTON, 4,
            new Step(ModItems.HEAVY_CRANKSHAFT, 2, 80.0), new Step(ModItems.REINFORCED_PISTON, 4, 24.0), new Step(ModItems.REINFORCED_PISTON, 4, 24.0), new Step(ModItems.WATER_PUMP, 2, 28.0),
            new Step(ModItems.FUEL_FEEDER, 2, 16.0), new Step(ModItems.TURBOCHARGER, 1, 30.0), new Step(ModItems.IGNITER, 2, 14.0)),
    /** Os a jato nao giram eixos: parados no chao, nao servem para nada. */
    JET(EngineSize.JET, 1_000.0, ModItems.TURBINE_BLADE, 4,
            new Step(ModItems.JET_FAN, 1, 60.0), new Step(ModItems.JET_COMPRESSOR, 1, 70.0), new Step(ModItems.JET_COMBUSTOR, 1, 60.0), new Step(ModItems.JET_TURBINE, 1, 60.0),
            new Step(ModItems.FUEL_FEEDER, 1, 8.0), new Step(ModItems.IGNITER, 1, 7.0)),
    TURBOFAN(EngineSize.TURBOFAN, 1_000.0, ModItems.TURBINE_BLADE, 16,
            new Step(ModItems.JET_FAN, 4, 240.0), new Step(ModItems.JET_COMPRESSOR, 4, 280.0), new Step(ModItems.JET_COMBUSTOR, 3, 180.0), new Step(ModItems.JET_TURBINE, 4, 240.0),
            new Step(ModItems.FUEL_FEEDER, 2, 16.0), new Step(ModItems.IGNITER, 2, 14.0));

    /** Etapas do plano mais comprido. */
    static final int MOST_STEPS = 7;

    /** @param massKg das pecas todas desta etapa */
    record Step(Supplier<? extends Item> item, int count, double massKg) {}

    private final EngineSize size;
    private final double benchWatts;
    private final Supplier<? extends Item> spare;
    private final int spares;
    private final List<Step> steps;

    EnginePlan(EngineSize size, double benchWatts, Supplier<? extends Item> spare, int spares, Step... steps) {
        this.size = size;
        this.benchWatts = benchWatts;
        this.spare = spare;
        this.spares = spares;
        this.steps = List.of(steps);
    }

    EngineSize size() {
        return size;
    }

    /** Fora de um veiculo nao ha vento para esfriar: o regulador nao deixa passar disto (W). */
    double benchWatts() {
        return benchWatts;
    }

    List<Step> steps() {
        return steps;
    }

    /** Pistoes, ou palhetas, que uma revisao gasta. */
    ItemStack spares() {
        return new ItemStack(spare.get(), spares);
    }

    /** O bloco com as primeiras {@code done} etapas (kg). */
    double massKg(int done) {
        return size.massKg() - steps.subList(Math.min(done, steps.size()), steps.size()).stream().mapToDouble(Step::massKg).sum();
    }

    /** Peca de qualquer motor. */
    static boolean isPart(ItemStack stack) {
        for (EnginePlan plan : values()) {
            for (Step s : plan.steps) {
                if (stack.is(s.item().get())) {
                    return true;
                }
            }
        }
        return false;
    }
}

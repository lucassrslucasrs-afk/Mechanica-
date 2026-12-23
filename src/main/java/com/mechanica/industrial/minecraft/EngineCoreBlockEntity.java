package com.mechanica.industrial.minecraft;

import com.mechanica.industrial.engine.EngineSpec;
import com.mechanica.industrial.engine.FuelEngineSpecs;
import com.mechanica.industrial.machine.MachineIssue;
import com.mechanica.industrial.modular.ModularBlueprint;
import com.mechanica.industrial.modular.ModularLayout;
import com.mechanica.industrial.modular.ModularPerformance;
import com.mechanica.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

/** Nucleo de motor grande: a potencia sai dos modulos ligados a ele. */
public final class EngineCoreBlockEntity extends EngineBlockEntity {
    private static final int FUEL_SLOTS = 9;
    private static final double INERTIA = 20.0;

    private final ModularCore core = new ModularCore(ModularBlueprint.ENGINE);
    /** Giro dos modulos: o do proprio nucleo, se a montagem esta certa. */
    private final MotionSource rotors = new MotionSource() {
        @Override
        public double shaftRate() {
            return 0.0;
        }

        @Override
        public double workRate() {
            return core.layout().valid() ? Math.abs(EngineCoreBlockEntity.this.shaftRate()) : 0.0;
        }
    };

    /** Ate a primeira busca vale a ficha do motor pequeno, mas nada queima com a montagem incompleta. */
    public EngineCoreBlockEntity(BlockPos pos, BlockState blockState) {
        super(ModBlockEntities.ENGINE_CORE.get(), pos, blockState, FUEL_SLOTS, FuelEngineSpecs.MACHINE, EngineSpec.STANDARD, INERTIA);
    }

    @Override
    protected void run(ServerLevel server) {
        if (core.refresh(server, worldPosition, rotors) && core.layout().valid()) {
            ModularLayout l = core.layout();
            resize(ModularPerformance.engineMachine(l), ModularPerformance.engine(l), ModularPerformance.engineInertia(l));
        }
        if (core.layout().valid()) {
            super.run(server);
            return;
        }
        idle(server);
        MachineIssue issue = MachineIssue.of(MachineIssue.Kind.BAD_STRUCTURE);
        setState(issue.state(), issue);
    }

    @Override
    protected Component details() {
        return super.details().copy().append(" | ").append(core.describe());
    }
}

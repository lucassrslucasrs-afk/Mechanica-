package com.mechanica.electrical.minecraft;

import com.mechanica.data.migration.MigrationChain;
import com.mechanica.electrical.generator.Dynamo;
import com.mechanica.electrical.generator.GeneratorStatus;
import com.mechanica.mechanical.NodeSpec;
import com.mechanica.physics.power.LoadProfile;
import com.mechanica.registry.ModBlockEntities;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

/** Gerador. O eixo pesa conforme a corrente que sai. */
public final class GeneratorBlockEntity extends RotaryMachineBlockEntity {
    private static final MigrationChain<CompoundTag> MIGRATIONS = MigrationChain.<CompoundTag>builder(1).build();
    private static final double INERTIA = 15.0;
    private static final double LOAD_STEP = 0.01;

    private final Dynamo dynamo = new Dynamo();
    private LoadProfile load = dynamo.load(0.0, 0.0);

    public GeneratorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.GENERATOR.get(), pos, state);
    }

    @Override
    protected NodeSpec nodeSpec() {
        return NodeSpec.passive().withInertia(INERTIA).withLoad(load);
    }

    @Override
    protected void run(ServerLevel server, LevelWires wires) {
        double omega = shaftState().omega();
        double amperes = wires.amperes(worldPosition);
        dynamo.update(omega, wires.volts(worldPosition), amperes);
        wires.setSource(worldPosition, dynamo.source());
        LoadProfile now = dynamo.load(omega, amperes);
        if (differs(now.viscous(), load.viscous(), LOAD_STEP)) {
            load = now;
            setShaftLoad(load);
        }
    }

    @Override
    protected Component describe() {
        double omega = shaftState().omega();
        double amperes = level instanceof ServerLevel server ? LevelWires.get(server).amperes(worldPosition) : 0.0;
        GeneratorStatus status = Dynamo.MACHINE.status(omega, amperes);
        Component state = Component.translatable("electric.mechanica.generator." + status.name().toLowerCase(Locale.ROOT));
        return level instanceof ServerLevel server ? state.copy().append(" | ").append(Meter.text(server, worldPosition)) : state;
    }

    @Override
    protected MigrationChain<CompoundTag> migrationChain() {
        return MIGRATIONS;
    }

    @Override
    protected void writeData(CompoundTag tag, HolderLookup.Provider registries) {}

    @Override
    protected void readData(CompoundTag tag, HolderLookup.Provider registries) {}
}

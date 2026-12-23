package com.mechanica.fluid.minecraft;

import com.mechanica.api.network.Face;
import com.mechanica.api.sensor.Quantity;
import com.mechanica.data.migration.MigrationChain;
import com.mechanica.fluid.PumpSpec;
import com.mechanica.fluid.grid.PipePart;
import com.mechanica.industrial.minecraft.ShaftNodeBlockEntity;
import com.mechanica.mechanical.Friction;
import com.mechanica.mechanical.NodeSpec;
import com.mechanica.physics.power.LoadProfile;
import com.mechanica.physics.rotation.Rotation;
import com.mechanica.registry.ModBlockEntities;
import com.mechanica.structures.minecraft.LevelStructureView;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Bomba centrifuga: a pressao cresce com o quadrado da rotacao, e o eixo sente o peso do que ela empurra. */
public final class FluidPumpBlockEntity extends ShaftNodeBlockEntity {
    private static final MigrationChain<CompoundTag> MIGRATIONS = MigrationChain.<CompoundTag>builder(1).build();
    private static final double NOMINAL_OMEGA = Rotation.rpmToRadPerSecond(240.0);
    /** 35 bar parada contra a parede; 150 mB por segundo sem nada segurando. */
    private static final PumpSpec PUMP = new PumpSpec(3.5e6, 0.006, 0.8);
    /** Acima disto nao adianta girar mais depressa. */
    private static final double MAX_SPEED = 1.25;
    /** Abaixo desta rotacao (rad/s) o torque nao cresce mais, para a bomba conseguir partir. */
    private static final double START_OMEGA = 5.0;
    /** Diferenca de torque que vale refazer a conta da rede. */
    private static final double TORQUE_STEP = 0.05;
    private static final NodeSpec BODY = NodeSpec.passive().withInertia(4.0).withFriction(new Friction(3.0, 0.1));

    private double torque;

    public FluidPumpBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.FLUID_PUMP.get(), pos, state);
    }

    private Face outlet() {
        return LevelStructureView.toFace(getBlockState().getValue(FluidPumpBlock.FACING));
    }

    private LoadProfile load() {
        return torque == 0.0 ? null : new LoadProfile(torque, 0.0, 0.0);
    }

    @Override
    protected NodeSpec nodeSpec() {
        return BODY.withLoad(load());
    }

    @Override
    protected Set<Face> shaftEnds() {
        EnumSet<Face> ends = EnumSet.allOf(Face.class);
        ends.remove(outlet());
        ends.remove(outlet().opposite());
        return ends;
    }

    @Override
    protected void joined(ServerLevel server) {
        LevelPipes.get(server).add(worldPosition, PipePart.pump(outlet(), PUMP));
    }

    @Override
    protected void left(ServerLevel server) {
        LevelPipes.get(server).remove(worldPosition);
    }

    static void serverTick(Level level, BlockPos pos, BlockState state, FluidPumpBlockEntity be) {
        if (level instanceof ServerLevel server) {
            be.run(LevelPipes.get(server));
        }
    }

    private void run(LevelPipes pipes) {
        double omega = Math.abs(shaftState().omega());
        pipes.setControl(worldPosition, Math.min(MAX_SPEED, omega / NOMINAL_OMEGA));
        double now = pipes.pumpWatts(worldPosition) / Math.max(START_OMEGA, omega);
        if ((now == 0.0) != (torque == 0.0) || Math.abs(now - torque) > TORQUE_STEP * torque) {
            torque = now;
            setShaftLoad(load());
        }
    }

    @Override
    public Map<Quantity, Double> measurements() {
        Map<Quantity, Double> out = super.measurements();
        out.putAll(PipeMeasures.of(level, worldPosition));
        return out;
    }

    @Override
    protected MigrationChain<CompoundTag> migrationChain() {
        return MIGRATIONS;
    }

    /** Nada proprio: rotacao e vazao pertencem as redes. */
    @Override
    protected void writeData(CompoundTag tag, HolderLookup.Provider registries) {}

    @Override
    protected void readData(CompoundTag tag, HolderLookup.Provider registries) {}
}

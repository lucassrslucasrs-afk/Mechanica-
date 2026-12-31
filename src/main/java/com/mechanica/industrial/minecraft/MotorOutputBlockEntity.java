package com.mechanica.industrial.minecraft;

import com.mechanica.api.network.Face;
import com.mechanica.data.migration.MigrationChain;
import com.mechanica.mechanical.Friction;
import com.mechanica.mechanical.NodeSpec;
import com.mechanica.physics.power.TorqueSource;
import com.mechanica.registry.ModBlockEntities;
import java.util.Objects;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Saida extra: o controlador do motor diz por onde ela solta a forca e quanto. Se o controlador para de mandar (foi
 * quebrado, o motor ficou incompleto), a saida para sozinha em dois segundos.
 */
public final class MotorOutputBlockEntity extends ShaftNodeBlockEntity {
    private static final MigrationChain<CompoundTag> MIGRATIONS = MigrationChain.<CompoundTag>builder(1).build();
    private static final Friction BEARINGS = new Friction(2.0, 0.04);
    private static final int TIMEOUT_TICKS = 40;

    private Face end;
    private TorqueSource torque;
    private double watts;
    private int silence;

    public MotorOutputBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.MOTOR_OUTPUT.get(), pos, state);
    }

    @Override
    protected NodeSpec nodeSpec() {
        return (torque == null ? NodeSpec.passive() : NodeSpec.source(torque, watts, 1)).withInertia(5.0).withFriction(BEARINGS);
    }

    @Override
    protected Set<Face> shaftEnds() {
        return end == null ? Set.of() : Set.of(end);
    }

    /** Chamado pelo controlador: o lado de saida, a fonte e a potencia que entra (W). */
    public void feed(Face side, TorqueSource source, double inputWatts) {
        silence = 0;
        if (!Objects.equals(side, end) || !Objects.equals(source, torque)) {
            end = side;
            torque = source;
            watts = inputWatts;
            rejoin();
        } else if (Math.abs(inputWatts - watts) > 1e-3 * Math.max(1.0, watts)) {
            watts = inputWatts;
            setShaftPower(watts);
        }
    }

    public double watts() {
        return watts;
    }

    static void serverTick(Level level, BlockPos pos, BlockState state, MotorOutputBlockEntity be) {
        if (be.torque != null && ++be.silence > TIMEOUT_TICKS) {
            be.watts = 0.0;
            be.torque = null; // sem motor: vira um pedaco de eixo parado, ainda ligado
            be.rejoin();
        }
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

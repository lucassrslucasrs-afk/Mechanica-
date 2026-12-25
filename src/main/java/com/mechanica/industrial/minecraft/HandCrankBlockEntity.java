package com.mechanica.industrial.minecraft;

import com.mechanica.api.network.Face;
import com.mechanica.data.migration.MigrationChain;
import com.mechanica.mechanical.Friction;
import com.mechanica.mechanical.NodeSpec;
import com.mechanica.physics.power.TorqueSource;
import com.mechanica.registry.ModBlockEntities;
import com.mechanica.structures.minecraft.LevelStructureView;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Manivela. 600 W, um pouco mais que um braco de verdade, para o gerador pegar rotacao em uns cinco segundos; engrenagens dentro dela chegam a rotacao das maquinas. */
public final class HandCrankBlockEntity extends ShaftNodeBlockEntity {
    public static final TorqueSource ARM = new TorqueSource(130.0, 30.0, 65.0, 1.0, 600.0);
    private static final MigrationChain<CompoundTag> MIGRATIONS = MigrationChain.<CompoundTag>builder(1).build();
    private static final Friction BEARINGS = new Friction(0.5, 0.01);
    private static final double INERTIA = 3.0;
    /** Quanto dura um empurrao: mais que o intervalo entre dois cliques de quem segura o botao. */
    private static final int PUSH_TICKS = 10;

    private int push;
    private boolean backwards;

    public HandCrankBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.HAND_CRANK.get(), pos, state);
    }

    private double watts() {
        return push > 0 ? ARM.ratedInputPower() : 0.0;
    }

    @Override
    protected NodeSpec nodeSpec() {
        return NodeSpec.source(ARM, watts(), backwards ? -1 : 1).withInertia(INERTIA).withFriction(BEARINGS);
    }

    @Override
    protected Set<Face> shaftEnds() {
        return Set.of(LevelStructureView.toFace(getBlockState().getValue(HandCrankBlock.FACING).getOpposite()));
    }

    public void turn(boolean back) {
        boolean still = push == 0;
        push = PUSH_TICKS;
        if (back != backwards) {
            backwards = back;
            rejoin(); // o sentido da fonte faz parte da ficha do no
        } else if (still) {
            setShaftPower(watts());
        }
    }

    static void serverTick(Level level, BlockPos pos, BlockState state, HandCrankBlockEntity be) {
        if (be.push > 0 && --be.push == 0) {
            be.setShaftPower(0.0);
        }
    }

    @Override
    protected MigrationChain<CompoundTag> migrationChain() {
        return MIGRATIONS;
    }

    /** Nada proprio: solta, ela para. */
    @Override
    protected void writeData(CompoundTag tag, HolderLookup.Provider registries) {}

    @Override
    protected void readData(CompoundTag tag, HolderLookup.Provider registries) {}
}

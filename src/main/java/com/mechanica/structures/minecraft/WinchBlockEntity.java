package com.mechanica.structures.minecraft;

import com.mechanica.api.network.Face;
import com.mechanica.data.migration.MigrationChain;
import com.mechanica.industrial.minecraft.ShaftNodeBlockEntity;
import com.mechanica.mechanical.Friction;
import com.mechanica.mechanical.NodeSpec;
import com.mechanica.physics.power.LoadProfile;
import com.mechanica.registry.ModBlockEntities;
import com.mechanica.structures.tether.Reel;
import java.util.EnumSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** O tambor do guincho: a cada meio segundo enrola ou solta o cabo pelo giro do eixo e cobra do eixo a tracao vezes o raio. */
public final class WinchBlockEntity extends ShaftNodeBlockEntity {
    private static final MigrationChain<CompoundTag> MIGRATIONS = MigrationChain.<CompoundTag>builder(1).build();
    private static final NodeSpec BODY = NodeSpec.passive().withInertia(2.0).withFriction(new Friction(2.0, 0.05));
    private static final int EVERY = 2;
    private static final double DT = EVERY / 20.0;
    private double torque;
    private double tension;

    public WinchBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.WINCH.get(), pos, state);
    }

    public double tension() {
        return tension;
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
        ends.remove(Face.UP);
        return ends;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, WinchBlockEntity be) {
        if (level.getGameTime() % EVERY == 0 && level instanceof ServerLevel server) {
            double omega = be.shaftState().omega();
            be.tension = StructureManager.get(server).winch(LevelStructureView.toGridPos(pos), omega, DT);
            double now = Reel.torque(be.tension);
            if (Math.abs(now - be.torque) > 0.05 * Math.max(1.0, be.torque)) {
                be.torque = now;
                be.setShaftLoad(be.load());
            }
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

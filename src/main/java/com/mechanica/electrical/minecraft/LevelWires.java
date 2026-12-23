package com.mechanica.electrical.minecraft;

import com.mechanica.Mechanica;
import com.mechanica.config.MechanicaConfig;
import com.mechanica.electrical.ElectricalLoad;
import com.mechanica.electrical.grid.WireGrid;
import com.mechanica.electrical.grid.WirePart;
import com.mechanica.physics.electrical.SourceModel;
import com.mechanica.structures.minecraft.LevelStructureView;
import com.mechanica.structures.selection.GridPos;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

/** Fiacao de cada mundo do servidor. Nao e salva: cada peca se inscreve ao carregar. */
public final class LevelWires {
    private static final double TICK_SECONDS = 0.05;
    private static final Map<ServerLevel, LevelWires> LEVELS = new WeakHashMap<>();

    private final WireGrid grid = new WireGrid(MechanicaConfig.serverSettings().maxNetworkNodes());

    private LevelWires() {}

    public static LevelWires get(ServerLevel level) {
        return LEVELS.computeIfAbsent(level, l -> new LevelWires());
    }

    /** Depois das block entities: elas ja disseram o que dao e o que pedem. */
    static void tick(ServerLevel level) {
        LevelWires wires = LEVELS.get(level);
        if (wires == null) {
            return;
        }
        for (GridPos p : wires.grid.advance(TICK_SECONDS)) {
            BlockPos pos = LevelStructureView.toBlockPos(p);
            level.sendParticles(ParticleTypes.LARGE_SMOKE, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 8, 0.2, 0.2, 0.2, 0.02);
            level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.5F, 1.2F);
            level.destroyBlock(pos, true);
        }
    }

    static void forget(ServerLevel level) {
        LEVELS.remove(level);
    }

    public void add(BlockPos pos, WirePart part) {
        if (!grid.add(LevelStructureView.toGridPos(pos), part)) {
            Mechanica.LOGGER.warn("[mechanica] Rede eletrica cheia ({} pecas): bloco em {} ignorado", grid.size(), pos);
        }
    }

    public void remove(BlockPos pos) {
        grid.remove(LevelStructureView.toGridPos(pos));
    }

    void setSource(BlockPos pos, SourceModel source) {
        grid.setSource(LevelStructureView.toGridPos(pos), source);
    }

    public void setLoad(BlockPos pos, ElectricalLoad load) {
        grid.setLoad(LevelStructureView.toGridPos(pos), load);
    }

    void setClosed(BlockPos pos, boolean closed) {
        grid.setClosed(LevelStructureView.toGridPos(pos), closed);
    }

    void resetTransformer(BlockPos pos) {
        grid.resetTransformer(LevelStructureView.toGridPos(pos));
    }

    public double volts(BlockPos pos) {
        return grid.volts(LevelStructureView.toGridPos(pos));
    }

    double outputVolts(BlockPos pos) {
        return grid.outputVolts(LevelStructureView.toGridPos(pos));
    }

    double amperes(BlockPos pos) {
        return grid.amperes(LevelStructureView.toGridPos(pos));
    }

    public double loadWatts(BlockPos pos) {
        return grid.loadWatts(LevelStructureView.toGridPos(pos));
    }

    double transformedWatts(BlockPos pos) {
        return grid.transformedWatts(LevelStructureView.toGridPos(pos));
    }

    boolean tripped(BlockPos pos) {
        return grid.tripped(LevelStructureView.toGridPos(pos));
    }
}

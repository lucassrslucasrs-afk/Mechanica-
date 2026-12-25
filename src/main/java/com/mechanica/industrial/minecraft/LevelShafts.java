package com.mechanica.industrial.minecraft;

import com.mechanica.Mechanica;
import com.mechanica.api.network.Face;
import com.mechanica.config.MechanicaConfig;
import com.mechanica.mechanical.NodeSpec;
import com.mechanica.mechanical.NodeState;
import com.mechanica.mechanical.grid.Cog;
import com.mechanica.mechanical.grid.ShaftGrid;
import com.mechanica.mechanical.grid.Transmission;
import com.mechanica.physics.power.LoadProfile;
import com.mechanica.structures.minecraft.LevelStructureView;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/**
 * Rede mecanica de cada mundo do servidor. Nao e salva: cada bloco se inscreve ao carregar, e os eixos retomam a rotacao
 * em poucos segundos.
 */
public final class LevelShafts {
    private static final double TICK_SECONDS = 0.05;
    private static final Map<ServerLevel, LevelShafts> LEVELS = new WeakHashMap<>();

    private final ShaftGrid grid = new ShaftGrid(MechanicaConfig.serverSettings().maxNetworkNodes());

    private LevelShafts() {}

    public static LevelShafts get(ServerLevel level) {
        return LEVELS.computeIfAbsent(level, l -> new LevelShafts());
    }

    static void tick(ServerLevel level) {
        LevelShafts shafts = LEVELS.get(level);
        if (shafts != null) {
            shafts.grid.advance(TICK_SECONDS);
        }
    }

    static void forget(ServerLevel level) {
        LEVELS.remove(level);
    }

    void add(BlockPos pos, NodeSpec spec, Set<Face> ends, Map<Face, Transmission> transmissions, Cog cog) {
        if (!grid.add(LevelStructureView.toGridPos(pos), spec, ends, transmissions, cog)) {
            Mechanica.LOGGER.warn("[mechanica] Rede mecanica cheia ({} nos): bloco em {} ignorado", grid.size(), pos);
        }
    }

    void connectBelt(BlockPos a, BlockPos b, double ratio, double efficiency) {
        grid.connectBelt(LevelStructureView.toGridPos(a), LevelStructureView.toGridPos(b), ratio, efficiency);
    }

    void disconnectBelt(BlockPos a, BlockPos b) {
        grid.disconnectBelt(LevelStructureView.toGridPos(a), LevelStructureView.toGridPos(b));
    }

    /** Blocos que giram presos a este: a velocidade deste dividida pela de cada um. */
    Map<BlockPos, Double> speedRatios(BlockPos pos) {
        Map<BlockPos, Double> out = new HashMap<>();
        grid.speedRatios(LevelStructureView.toGridPos(pos)).forEach((p, ratio) -> out.put(LevelStructureView.toBlockPos(p), ratio));
        return out;
    }

    void remove(BlockPos pos) {
        grid.remove(LevelStructureView.toGridPos(pos));
    }

    boolean contains(BlockPos pos) {
        return grid.contains(LevelStructureView.toGridPos(pos));
    }

    NodeState state(BlockPos pos) {
        return grid.state(LevelStructureView.toGridPos(pos));
    }

    void setTransmission(BlockPos pos, Face end, Transmission t) {
        grid.setTransmission(LevelStructureView.toGridPos(pos), end, t);
    }

    void setLoad(BlockPos pos, LoadProfile load) {
        grid.setLoad(LevelStructureView.toGridPos(pos), load);
    }

    void setInputPower(BlockPos pos, double watts) {
        grid.setInputPower(LevelStructureView.toGridPos(pos), watts);
    }
}

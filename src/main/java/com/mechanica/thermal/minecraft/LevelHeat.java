package com.mechanica.thermal.minecraft;

import com.mechanica.Mechanica;
import com.mechanica.config.MechanicaConfig;
import com.mechanica.structures.minecraft.LevelStructureView;
import com.mechanica.thermal.grid.HeatGrid;
import com.mechanica.thermal.grid.HeatSocket;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/** Condutores e aquecedores de cada mundo do servidor. A temperatura de cada um e guardada pelo bloco. */
final class LevelHeat {
    private static final int INTERVAL = 4;
    private static final double SECONDS = INTERVAL * 0.05;
    private static final Map<ServerLevel, LevelHeat> LEVELS = new WeakHashMap<>();

    private final HeatGrid grid = new HeatGrid(MechanicaConfig.serverSettings().maxNetworkNodes());

    private LevelHeat() {}

    static LevelHeat get(ServerLevel level) {
        return LEVELS.computeIfAbsent(level, l -> new LevelHeat());
    }

    static void tick(ServerLevel level) {
        LevelHeat heat = LEVELS.get(level);
        if (heat != null && level.getGameTime() % INTERVAL == 0) {
            heat.grid.advance(SECONDS, MechanicaConfig.serverSettings().ambientTemperatureKelvin(), (cell, side) -> {
                BlockPos next = LevelStructureView.toBlockPos(cell.relative(side));
                return level.isLoaded(next) && level.getBlockEntity(next) instanceof HeatSocket socket ? socket.heatPort(side.opposite()) : null;
            });
        }
    }

    static void forget(ServerLevel level) {
        LEVELS.remove(level);
    }

    void add(BlockPos pos, HeatGrid.Cell cell, double kelvin) {
        if (!grid.add(LevelStructureView.toGridPos(pos), cell, kelvin)) {
            Mechanica.LOGGER.warn("[mechanica] Rede de calor cheia ({} pecas): bloco em {} ignorado", grid.size(), pos);
        }
    }

    void remove(BlockPos pos) {
        grid.remove(LevelStructureView.toGridPos(pos));
    }

    void setPower(BlockPos pos, double watts) {
        grid.setPower(LevelStructureView.toGridPos(pos), watts);
    }

    /** NaN se o bloco nao esta na rede. */
    double kelvin(BlockPos pos) {
        return grid.kelvin(LevelStructureView.toGridPos(pos));
    }
}

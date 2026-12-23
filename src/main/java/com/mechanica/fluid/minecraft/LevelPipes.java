package com.mechanica.fluid.minecraft;

import com.mechanica.Mechanica;
import com.mechanica.config.MechanicaConfig;
import com.mechanica.fluid.FluidPhase;
import com.mechanica.fluid.FluidProperties;
import com.mechanica.fluid.grid.PipeGrid;
import com.mechanica.fluid.grid.PipePart;
import com.mechanica.structures.minecraft.LevelStructureView;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.fluids.FluidType;

/** Tubulacoes de cada mundo do servidor. Nao e salva: cada peca se inscreve ao carregar. */
public final class LevelPipes {
    private static final int INTERVAL = 4;
    private static final double SECONDS = INTERVAL * 0.05;
    /** O jogo conta viscosidade em milesimos da da agua, que e 1 mPa·s. */
    private static final double VISCOSITY_UNIT = 1.0e-6;
    private static final double SPECIFIC_HEAT = 4186.0;
    private static final double MIN_KELVIN = 1.0;
    private static final double MAX_KELVIN = 1.0e4;
    private static final Map<ServerLevel, LevelPipes> LEVELS = new WeakHashMap<>();

    private final PipeGrid grid = new PipeGrid(MechanicaConfig.serverSettings().maxNetworkNodes(), LevelPipes::properties);

    private LevelPipes() {}

    static LevelPipes get(ServerLevel level) {
        return LEVELS.computeIfAbsent(level, l -> new LevelPipes());
    }

    static void tick(ServerLevel level) {
        LevelPipes pipes = LEVELS.get(level);
        if (pipes != null && level.getGameTime() % INTERVAL == 0) {
            pipes.grid.advance(SECONDS, (part, side) -> PipePorts.find(level, part, side));
        }
    }

    static void forget(ServerLevel level) {
        LEVELS.remove(level);
    }

    /** Qualquer liquido serve, tambem de outros mods; gases nao. */
    private static FluidProperties properties(String fluid) {
        FluidType type = BuiltInRegistries.FLUID.get(ResourceLocation.parse(fluid)).getFluidType();
        return type.getDensity() <= 0 ? null : new FluidProperties(FluidPhase.LIQUID, type.getDensity(), 0.0,
                Math.max(1, type.getViscosity()) * VISCOSITY_UNIT, SPECIFIC_HEAT, MIN_KELVIN, MAX_KELVIN);
    }

    void add(BlockPos pos, PipePart part) {
        if (!grid.add(LevelStructureView.toGridPos(pos), part)) {
            Mechanica.LOGGER.warn("[mechanica] Rede de canos cheia ({} pecas): bloco em {} ignorado", grid.size(), pos);
        }
    }

    void remove(BlockPos pos) {
        grid.remove(LevelStructureView.toGridPos(pos));
    }

    void setControl(BlockPos pos, double value) {
        grid.setControl(LevelStructureView.toGridPos(pos), value);
    }

    /** Vazao (m³/s). */
    double flow(BlockPos pos) {
        return grid.flow(LevelStructureView.toGridPos(pos));
    }

    double pumpWatts(BlockPos pos) {
        return grid.pumpWatts(LevelStructureView.toGridPos(pos));
    }

    /** Id do fluido que passou por ultimo, ou nulo. */
    String fluid(BlockPos pos) {
        return grid.fluid(LevelStructureView.toGridPos(pos));
    }
}

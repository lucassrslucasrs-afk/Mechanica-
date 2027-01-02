package com.mechanica.electrical.minecraft;

import com.mechanica.Mechanica;
import com.mechanica.config.MechanicaConfig;
import com.mechanica.electrical.ElectricalLoad;
import com.mechanica.electrical.grid.CableGrade;
import com.mechanica.electrical.grid.WireGrid;
import com.mechanica.electrical.grid.WirePart;
import com.mechanica.physics.electrical.SourceModel;
import com.mechanica.structures.minecraft.LevelStructureView;
import com.mechanica.structures.selection.GridPos;
import com.mechanica.world.effect.Effects;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/** Fiacao de cada mundo do servidor. Nao e salva: cada peca se inscreve ao carregar. */
public final class LevelWires {
    private static final double TICK_SECONDS = 0.05;
    /** Intervalo entre avisos da corrente aos jogadores. */
    private static final int SHOW_TICKS = 10;
    private static final Map<ServerLevel, LevelWires> LEVELS = new WeakHashMap<>();

    private final WireGrid grid = new WireGrid(MechanicaConfig.serverSettings().maxNetworkNodes());

    private LevelWires() {}

    public static LevelWires get(ServerLevel level) {
        return LEVELS.computeIfAbsent(level, l -> {
            LevelWires w = new LevelWires();
            SpanData.get(l).spans.forEach((s, m) -> w.grid.addSpan(s, m, CableGrade.AERIAL));
            return w;
        });
    }

    // ---------- cabos aereos ----------

    /**
     * Liga dois postes por cima.
     *
     * @return falso se ja estao ligados
     */
    public boolean span(ServerLevel level, BlockPos a, BlockPos b, double meters) {
        WireGrid.Span s = new WireGrid.Span(LevelStructureView.toGridPos(a), LevelStructureView.toGridPos(b));
        SpanData data = SpanData.get(level);
        if (data.spans.containsKey(s)) {
            return false;
        }
        data.spans.put(s, meters);
        data.changed();
        grid.addSpan(s, meters, CableGrade.AERIAL);
        return true;
    }

    /** Tira os cabos aereos de um poste. @return quantos */
    public int unspan(ServerLevel level, BlockPos pole) {
        GridPos p = LevelStructureView.toGridPos(pole);
        SpanData data = SpanData.get(level);
        java.util.List<WireGrid.Span> gone = data.spans.keySet().stream().filter(s -> s.a().equals(p) || s.b().equals(p)).toList();
        gone.forEach(s -> {
            data.spans.remove(s);
            grid.removeSpan(s);
        });
        if (!gone.isEmpty()) {
            data.changed();
        }
        return gone.size();
    }

    /** Cabos aereos para desenhar: as duas pontas e o comprimento. */
    public static Map<WireGrid.Span, Double> spans(ServerLevel level) {
        return Map.copyOf(SpanData.get(level).spans);
    }

    static int spanVersion(ServerLevel level) {
        return SpanData.get(level).version;
    }

    public double spanAmperes(WireGrid.Span s) {
        return grid.spanAmperes(s);
    }

    /** Tipo do cabo no bloco, ou nulo. */
    public CableGrade grade(BlockPos pos) {
        return grid.grade(LevelStructureView.toGridPos(pos));
    }

    /** Depois das block entities: elas ja disseram o que dao e o que pedem. */
    static void tick(ServerLevel level) {
        LevelWires wires = LEVELS.get(level);
        if (wires == null) {
            return;
        }
        for (GridPos p : wires.grid.advance(TICK_SECONDS)) {
            BlockPos pos = LevelStructureView.toBlockPos(p);
            Effects.shortCircuit(level, pos);
            level.destroyBlock(pos, true);
        }
        java.util.List<WireGrid.Span> snapped = wires.grid.snappedSpans();
        if (!snapped.isEmpty()) {
            SpanData data = SpanData.get(level);
            for (WireGrid.Span s : snapped) {
                data.spans.remove(s);
                BlockPos mid = LevelStructureView.toBlockPos(new GridPos((s.a().x() + s.b().x()) / 2, (s.a().y() + s.b().y()) / 2, (s.a().z() + s.b().z()) / 2));
                Effects.shortCircuit(level, mid);
                net.minecraft.world.Containers.dropItemStack(level, mid.getX() + 0.5, mid.getY() + 0.5, mid.getZ() + 0.5,
                        new net.minecraft.world.item.ItemStack(com.mechanica.registry.ModItems.AERIAL_CABLE.get()));
            }
            data.changed();
        }
        SpanNetwork.send(level);
        if (level.getGameTime() % SHOW_TICKS == 0) {
            wires.grid.changedFlows((p, flow) -> {
                if (level.getBlockEntity(LevelStructureView.toBlockPos(p)) instanceof ElectricCableBlockEntity cable) {
                    cable.showFlow(level, flow);
                }
            });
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

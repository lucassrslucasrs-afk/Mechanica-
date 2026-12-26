package com.mechanica.structures.minecraft;

import com.mechanica.config.MechanicaConfig;
import com.mechanica.industrial.minecraft.SternTubeBlock;
import com.mechanica.physics.aero.FlightAxes;
import com.mechanica.physics.buoyancy.Hull;
import com.mechanica.physics.collision.CellBox;
import com.mechanica.physics.collision.CellShape;
import com.mechanica.structures.assembly.AssembledStructure;
import com.mechanica.structures.selection.GridPos;
import java.util.ArrayDeque;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.UnaryOperator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import org.joml.Vector3d;

/** Cascos: que blocos de uma estrutura seguram a agua, e a troca entre a agua do mundo e o vazio de dentro ao montar e desmontar. */
final class Hulls {
    private static final double WATER_DENSITY = 1000.0;
    /** kg por m3 do material das pecas de veiculo, que nao sao macicas. */
    private static final double PART_DENSITY = 3000.0;
    private static final FlightAxes NORTH = new FlightAxes(new Vector3d(0.0, 0.0, -1.0), new Vector3d(0.0, 1.0, 0.0));
    private static final int SILENT = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    private Hulls() {}

    /** kg por m3, com a mesma reducao dos blocos macicos: assim pedra afunda e madeira boia. */
    static double water() {
        return WATER_DENSITY * MechanicaConfig.serverSettings().structureWeightPercent() / 100.0;
    }

    /** @param axes nulo sem assento */
    static Hull of(AssembledStructure<BlockSnapshot> structure, FlightAxes axes) {
        Map<GridPos, Double> volumes = new HashMap<>();
        Set<GridPos> sealed = new HashSet<>();
        Set<GridPos> sloped = new HashSet<>();
        structure.parts().forEach((pos, part) -> {
            BlockState state = part.block().state();
            CellShape cell = LevelTerrainView.shape(state);
            BodyPanelBlock panel = state.getBlock() instanceof BodyPanelBlock p && p.sealed() ? p : null;
            if (panel != null || state.getBlock() instanceof SternTubeBlock || !(state.getBlock() instanceof FixedMass) && cell.full()) {
                sealed.add(pos);
                boolean slope = panel != null && panel.sloped();
                volumes.put(pos, slope ? 0.5 : 1.0);
                if (slope) {
                    sloped.add(pos);
                }
            } else if (state.getBlock() instanceof FixedMass solid) {
                volumes.put(pos, Math.min(1.0, solid.massKg(state) / PART_DENSITY));
            } else {
                double volume = 0.0;
                for (CellBox b : cell.boxes()) {
                    volume += (b.maxX() - b.minX()) * (b.maxY() - b.minY()) * (b.maxZ() - b.minZ());
                }
                volumes.put(pos, Math.min(1.0, volume));
            }
        });
        return new Hull(volumes, sealed, sloped, axes == null ? NORTH : axes);
    }

    /**
     * O barco saiu de dentro da agua: ela volta para onde ele estava na hora, em vez de escorrer aos poucos para o buraco.
     *
     * @param cells lugares do mundo que os blocos e o vazio do casco ocupavam
     */
    static void fill(ServerLevel level, Collection<GridPos> cells) {
        Set<GridPos> left = new HashSet<>(cells);
        while (!left.isEmpty()) {
            GridPos first = left.iterator().next();
            left.remove(first);
            Set<GridPos> layer = new HashSet<>(Set.of(first)); // um pedaco ligado, numa altura so
            ArrayDeque<GridPos> open = new ArrayDeque<>(layer);
            int border = 0;
            int wet = 0;
            while (!open.isEmpty()) {
                BlockPos p = LevelStructureView.toBlockPos(open.poll());
                for (Direction d : Direction.Plane.HORIZONTAL) {
                    GridPos next = LevelStructureView.toGridPos(p.relative(d));
                    if (left.remove(next)) {
                        layer.add(next);
                        open.add(next);
                    } else if (!layer.contains(next) && level.isLoaded(p.relative(d))) {
                        border++;
                        wet += level.getFluidState(p.relative(d)).isSourceOfType(Fluids.WATER) ? 1 : 0;
                    }
                }
            }
            if (2 * wet > border) { // mais agua do que terra em volta
                for (GridPos g : layer) {
                    BlockPos p = LevelStructureView.toBlockPos(g);
                    if (level.isLoaded(p) && (level.getBlockState(p).isAir() || level.getBlockState(p).getBlock() instanceof LiquidBlock)) {
                        level.setBlock(p, Blocks.WATER.defaultBlockState(), SILENT);
                    }
                }
            }
        }
    }

    /** O barco virou blocos dentro da agua: o vazio do casco fica seco. */
    static void drain(ServerLevel level, Collection<GridPos> dry, UnaryOperator<GridPos> place) {
        for (GridPos g : dry) {
            BlockPos p = LevelStructureView.toBlockPos(place.apply(g));
            if (level.isLoaded(p) && level.getBlockState(p).is(Blocks.WATER)) {
                level.setBlock(p, Blocks.AIR.defaultBlockState(), SILENT);
            }
        }
    }
}

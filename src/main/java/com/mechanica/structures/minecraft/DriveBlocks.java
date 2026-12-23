package com.mechanica.structures.minecraft;

import com.mechanica.api.network.Face;
import com.mechanica.industrial.minecraft.ShaftParts;
import com.mechanica.mechanical.grid.DriveTrace;
import com.mechanica.mechanical.grid.Transmission;
import com.mechanica.structures.assembly.AssembledStructure;
import com.mechanica.structures.selection.Bond;
import com.mechanica.structures.selection.GridPos;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Acha o que passa a forca do motor as rodas e helices: as pecas de transmissao do mod, mais as pontas das pecas de veiculo. */
public final class DriveBlocks {
    private DriveBlocks() {}

    /** Nulo se o bloco nao passa rotacao num veiculo. */
    private static DriveTrace.Node node(BlockState state, CompoundTag data, GridPos pos) {
        if (state.getBlock() instanceof VehicleEngineBlock) {
            Face front = LevelStructureView.toFace(state.getValue(VehicleEngineBlock.FACING));
            return DriveTrace.Node.of(Map.of(front, Transmission.DIRECT, front.opposite(), Transmission.DIRECT));
        }
        if (state.getBlock() instanceof WheelBlock) {
            return DriveTrace.Node.of(Map.of(LevelStructureView.toFace(state.getValue(WheelBlock.FACING)).opposite(), Transmission.DIRECT));
        }
        if (state.getBlock() instanceof PropellerBlock) { // o eixo atravessa o cubo: outra helice pode vir depois
            Face front = LevelStructureView.toFace(state.getValue(PropellerBlock.FACING));
            return DriveTrace.Node.of(Map.of(front, Transmission.DIRECT, front.opposite(), Transmission.DIRECT));
        }
        return ShaftParts.node(state, data, pos);
    }

    /** Se uma peca de veiculo tem ponta de eixo deste lado, para uma junta se virar para ela. */
    public static boolean hasEnd(BlockState state, Direction side) {
        DriveTrace.Node n = state.getBlock() instanceof VehiclePart ? node(state, null, new GridPos(0, 0, 0)) : null;
        return n != null && n.ends().containsKey(LevelStructureView.toFace(side));
    }

    static Map<GridPos, DriveTrace.Node> of(AssembledStructure<BlockSnapshot> structure) {
        Map<GridPos, DriveTrace.Node> out = new HashMap<>();
        structure.parts().forEach((pos, part) -> {
            DriveTrace.Node n = node(part.block().state(), part.block().data(), pos);
            if (n != null) {
                out.put(pos, n);
            }
        });
        return out;
    }

    /**
     * Pecas ligadas a motores, rodas e helices.
     *
     * @param joints lados em que duas delas se encostam e se encaixam
     */
    record Linked(Set<Bond> joints, Set<GridPos> blocks) {}

    /** Encaixes entre as pecas ligadas a motores, rodas e helices no mundo: elas vao com o veiculo mesmo sem cola. */
    static Linked links(Level level, Collection<GridPos> blocks, int maxBlocks) {
        Set<Bond> out = new HashSet<>();
        Set<GridPos> seen = new HashSet<>();
        for (GridPos start : blocks) {
            BlockState state = level.getBlockState(LevelStructureView.toBlockPos(start));
            if ((state.getBlock() instanceof VehicleEngineBlock || state.getBlock() instanceof WheelBlock || state.getBlock() instanceof PropellerBlock) && !seen.contains(start)) {
                DriveTrace.Cluster c = DriveTrace.from(start, p -> inWorld(level, p), maxBlocks);
                seen.addAll(c.turns().keySet());
                out.addAll(c.joints());
            }
        }
        return new Linked(out, seen);
    }

    private static DriveTrace.Node inWorld(Level level, GridPos p) {
        BlockPos pos = LevelStructureView.toBlockPos(p);
        if (!level.isLoaded(pos)) {
            return null;
        }
        BlockState state = level.getBlockState(pos);
        BlockEntity block = ShaftParts.is(state) ? level.getBlockEntity(pos) : null;
        return node(state, block == null ? null : block.saveWithoutMetadata(level.registryAccess()), p);
    }
}

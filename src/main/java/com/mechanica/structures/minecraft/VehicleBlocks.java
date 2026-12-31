package com.mechanica.structures.minecraft;

import com.mechanica.api.network.Face;
import com.mechanica.structures.assembly.AssembledStructure;
import com.mechanica.structures.selection.GridPos;
import com.mechanica.structures.vehicle.Cabin;
import com.mechanica.structures.vehicle.EngineSize;
import com.mechanica.structures.vehicle.Seat;
import com.mechanica.structures.vehicle.VehicleBlock;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.SortedMap;
import java.util.TreeMap;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** Acha as pecas de veiculo entre os blocos de uma estrutura, pelas tags. */
final class VehicleBlocks {
    private VehicleBlocks() {}

    /** O motor deste bloco; nulo se nao ha um, ou se ainda faltam pecas. */
    static EngineSize engine(BlockState state) {
        VehicleBlock b = state.getBlock() instanceof VehiclePart p ? p.vehicleBlock(state) : null;
        return b != null && b.spec() instanceof EngineSize size ? size : null;
    }

    /** O mesmo, contando os motores montados bloco a bloco, que guardam as medidas nos dados. */
    static EngineSize engine(BlockState state, net.minecraft.nbt.CompoundTag data) {
        return state.getBlock() instanceof BuiltVehicleEngine ? BuiltVehicleEngine.read(data) : engine(state);
    }

    static EngineSize engine(BlockSnapshot block) {
        return engine(block.state(), block.data());
    }

    static SortedMap<GridPos, VehicleBlock> partsOf(AssembledStructure<BlockSnapshot> structure) {
        SortedMap<GridPos, VehicleBlock> out = new TreeMap<>();
        structure.parts().forEach((pos, part) -> {
            BlockState state = part.block().state();
            EngineSize built = state.getBlock() instanceof BuiltVehicleEngine ? BuiltVehicleEngine.read(part.block().data()) : null;
            VehicleBlock block = built != null ? VehicleBlock.engine(built) : state.getBlock() instanceof BuiltVehicleEngine ? null : state.getBlock() instanceof WheelBlock w ? w.vehicleBlock(state, part.block().data()) : state.getBlock() instanceof HydraulicBlock h ? h.vehicleBlock(state, part.block().data()) : state.getBlock() instanceof VehiclePart p ? p.vehicleBlock(state) : null;
            if (block != null) {
                out.put(pos, block);
            }
        });
        return out;
    }

    /** Blocos que pegam vento; asas e helices fazem a propria conta. */
    static Set<GridPos> windyBlocks(AssembledStructure<BlockSnapshot> structure) {
        Set<GridPos> out = new HashSet<>(structure.parts().keySet());
        partsOf(structure).forEach((pos, part) -> {
            if (part.kind().hasOwnDrag()) {
                out.remove(pos);
            }
        });
        return out.isEmpty() ? structure.parts().keySet() : out;
    }

    /** Pecas inclinadas, por onde o vento escorrega. */
    static Set<GridPos> slopedBlocks(AssembledStructure<BlockSnapshot> structure) {
        Set<GridPos> out = new HashSet<>();
        structure.parts().forEach((pos, part) -> {
            if (part.block().state().getBlock() instanceof BodyPanelBlock panel && (panel.sloped() || !panel.sealed())) { // para-brisa tambem
                out.add(pos);
            }
        });
        return out;
    }

    /** Nucleos de fisica: um clique num deles desmonta a estrutura. */
    static List<GridPos> coresOf(AssembledStructure<BlockSnapshot> structure) {
        return structure.parts().entrySet().stream().filter(e -> e.getValue().block().state().getBlock() instanceof PhysicsCoreBlock).map(Map.Entry::getKey).toList();
    }

    static Cabin cabinOf(AssembledStructure<BlockSnapshot> structure) {
        List<Seat> seats = new ArrayList<>();
        Set<GridPos> controllers = new HashSet<>();
        structure.parts().forEach((pos, part) -> {
            BlockState state = part.block().state();
            if (state.is(StructureTags.SEAT) && state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
                Direction d = state.getValue(BlockStateProperties.HORIZONTAL_FACING);
                // a escada aponta para o encosto; quem senta olha para o outro lado
                Face facing = LevelStructureView.toFace(state.getBlock() instanceof StairBlock ? d.getOpposite() : d);
                seats.add(new Seat(pos, facing));
            } else if (state.is(StructureTags.CONTROLLER)) {
                controllers.add(pos);
            }
        });
        return Cabin.of(seats, controllers);
    }
}

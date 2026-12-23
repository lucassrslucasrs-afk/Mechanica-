package com.mechanica.structures.minecraft;

import com.mechanica.api.network.Face;
import com.mechanica.structures.assembly.AssembledStructure;
import com.mechanica.structures.selection.GridPos;
import com.mechanica.structures.vehicle.Cabin;
import com.mechanica.structures.vehicle.Seat;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** Acha as pecas de veiculo entre os blocos de uma estrutura, pelas tags. */
final class VehicleBlocks {
    private VehicleBlocks() {}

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

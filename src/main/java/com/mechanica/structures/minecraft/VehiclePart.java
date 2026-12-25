package com.mechanica.structures.minecraft;

import com.mechanica.structures.vehicle.VehicleBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Bloco que da uma funcao ao veiculo. */
public interface VehiclePart extends FixedMass {
    /** Nulo se a peca ainda nao esta pronta: vai junto, so como peso. */
    VehicleBlock vehicleBlock(BlockState state);
}

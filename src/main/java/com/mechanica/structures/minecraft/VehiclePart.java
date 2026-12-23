package com.mechanica.structures.minecraft;

import com.mechanica.structures.vehicle.VehicleBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Bloco que da uma funcao ao veiculo. */
interface VehiclePart extends FixedMass {
    VehicleBlock vehicleBlock(BlockState state);
}

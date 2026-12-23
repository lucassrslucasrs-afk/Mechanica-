package com.mechanica.automation.minecraft;

import com.mechanica.api.MechanicaCapabilities;
import com.mechanica.api.sensor.IMeasurable;
import com.mechanica.api.sensor.Quantity;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * O que da para medir num bloco: o que ele mesmo informa e, em qualquer bloco do jogo ou de outros mods, os itens e o
 * nivel de liquido.
 */
final class BlockReadings {
    private BlockReadings() {}

    /** @param side face do bloco por onde se mede */
    static Map<Quantity, Double> of(Level level, BlockPos pos, Direction side) {
        Map<Quantity, Double> out = new EnumMap<>(Quantity.class);
        if (!level.isLoaded(pos)) {
            return out;
        }
        IItemHandler items = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, side);
        if (items != null) {
            double count = 0.0;
            for (int i = 0; i < items.getSlots(); i++) {
                count += items.getStackInSlot(i).getCount();
            }
            out.put(Quantity.ITEM_COUNT, count);
        }
        IFluidHandler fluids = level.getCapability(Capabilities.FluidHandler.BLOCK, pos, side);
        if (fluids != null) {
            double amount = 0.0;
            double capacity = 0.0;
            for (int i = 0; i < fluids.getTanks(); i++) {
                amount += fluids.getFluidInTank(i).getAmount();
                capacity += fluids.getTankCapacity(i);
            }
            if (capacity > 0.0) {
                out.put(Quantity.FILL_FRACTION, amount / capacity);
            }
        }
        IMeasurable own = level.getCapability(MechanicaCapabilities.MEASURABLE, pos, side);
        if (own != null) {
            out.putAll(own.measurements()); // a simulacao vale mais que a contagem generica
        }
        return out;
    }
}

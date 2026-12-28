package com.mechanica.structures.minecraft;

import com.mechanica.config.MechanicaConfig;
import com.mechanica.storage.minecraft.StorageBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * Peso do que um deposito leva, contado ao montar: baus do jogo, contêiner, caixa a granel e reservatorio. O porta-malas fica de fora,
 * porque o que ha nele muda com o veiculo andando.
 */
final class CargoMass {
    /** kg de uma pilha cheia, de qualquer item: o jogo nao diz quanto cada um pesa. */
    static final double STACK_KG = 64.0;

    private CargoMass() {}

    static double of(Level level, BlockPos pos) {
        BlockEntity block = level.getBlockEntity(pos);
        if (block instanceof TrunkBlockEntity) {
            return 0.0;
        }
        double kg = 0.0;
        if (block instanceof Container chest) { // cada metade de um bau duplo conta a sua
            kg += of(chest);
        } else if (block instanceof StorageBlockEntity) {
            IItemHandler items = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, null);
            for (int i = 0; items != null && i < items.getSlots(); i++) {
                kg += of(items.getStackInSlot(i));
            }
            IFluidHandler liquid = level.getCapability(Capabilities.FluidHandler.BLOCK, pos, null);
            for (int i = 0; liquid != null && i < liquid.getTanks(); i++) {
                kg += of(liquid.getFluidInTank(i));
            }
        }
        return kg;
    }

    static double of(Container items) {
        double kg = 0.0;
        for (int i = 0; i < items.getContainerSize(); i++) {
            kg += of(items.getItem(i));
        }
        return kg;
    }

    private static double of(ItemStack stack) {
        return stack.isEmpty() ? 0.0 : STACK_KG * stack.getCount() / stack.getMaxStackSize();
    }

    /** Um balde e um metro cubico, com a mesma reducao dos blocos macicos. */
    private static double of(FluidStack fluid) {
        return fluid.isEmpty() ? 0.0 : Math.max(0, fluid.getFluidType().getDensity()) * (double) fluid.getAmount() / FluidType.BUCKET_VOLUME
                * MechanicaConfig.serverSettings().structureWeightPercent() / 100.0;
    }
}

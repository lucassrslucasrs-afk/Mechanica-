package com.mechanica.thermal.combustion;

import java.util.Optional;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;

/**
 * Liga os combustiveis do jogo a simulacao. Vale para qualquer item que a fornalha vanilla aceite, inclusive de
 * datapacks e outros mods: a energia vem do tempo de queima do proprio jogo.
 */
public final class VanillaFuels {
    private VanillaFuels() {}

    /** Vazio se o item nao e combustivel. */
    public static Optional<FuelSpec> of(ItemStack stack) {
        int ticks = stack.isEmpty() ? 0 : stack.getBurnTime(RecipeType.SMELTING);
        return ticks > 0 ? Optional.of(FuelSpec.ofBurnTicks(kind(stack), ticks)) : Optional.empty();
    }

    private static FuelKind kind(ItemStack stack) {
        if (stack.is(Items.COAL) || stack.is(Items.COAL_BLOCK)) {
            return FuelKind.COAL;
        }
        if (stack.is(Items.CHARCOAL)) {
            return FuelKind.CHARCOAL;
        }
        if (stack.is(Items.BLAZE_ROD)) {
            return FuelKind.BLAZE;
        }
        return stack.is(Items.LAVA_BUCKET) ? FuelKind.LAVA : FuelKind.BIOMASS;
    }

    /** Suprimento a partir de um slot. O recipiente (balde da lava) volta para o mesmo slot. */
    public static FuelSupply slot(Container container, int slot) {
        return new FuelSupply() {
            @Override
            public Optional<FuelSpec> peek() {
                ItemStack stack = container.getItem(slot);
                // um recipiente devolvido nao caberia junto de uma pilha: recusa em vez de perder o item
                return stack.hasCraftingRemainingItem() && stack.getCount() > 1 ? Optional.empty() : of(stack);
            }

            @Override
            public void take() {
                ItemStack stack = container.getItem(slot);
                if (stack.hasCraftingRemainingItem()) {
                    container.setItem(slot, stack.getCraftingRemainingItem());
                } else {
                    container.removeItem(slot, 1);
                }
                container.setChanged();
            }
        };
    }
}

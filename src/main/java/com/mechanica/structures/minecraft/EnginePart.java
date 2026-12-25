package com.mechanica.structures.minecraft;

import com.mechanica.registry.ModItems;
import java.util.function.Supplier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** O que se encaixa num bloco de motor, na ordem da montagem. */
enum EnginePart {
    CRANKSHAFT(ModItems.CRANKSHAFT, 12.0),
    FIRST_PISTON(ModItems.ENGINE_PISTON, 4.0),
    SECOND_PISTON(ModItems.ENGINE_PISTON, 4.0),
    FEEDER(ModItems.FUEL_FEEDER, 8.0),
    IGNITER(ModItems.IGNITER, 7.0);

    private final Supplier<? extends Item> item;
    private final double massKg;

    EnginePart(Supplier<? extends Item> item, double massKg) {
        this.item = item;
        this.massKg = massKg;
    }

    Item item() {
        return item.get();
    }

    double massKg() {
        return massKg;
    }

    static boolean isPart(ItemStack stack) {
        for (EnginePart p : values()) {
            if (stack.is(p.item())) {
                return true;
            }
        }
        return false;
    }
}

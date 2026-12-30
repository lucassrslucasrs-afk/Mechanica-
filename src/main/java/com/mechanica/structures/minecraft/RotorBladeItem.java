package com.mechanica.structures.minecraft;

import com.mechanica.structures.vehicle.RotorSpec;
import net.minecraft.world.item.Item;

/** Pa avulsa de rotor: clique no cubo para encaixar. */
public final class RotorBladeItem extends Item {
    private final RotorSpec.Blade blade;

    public RotorBladeItem(RotorSpec.Blade blade, Item.Properties properties) {
        super(properties);
        this.blade = blade;
    }

    public RotorSpec.Blade blade() {
        return blade;
    }

    public static String id(RotorSpec.Blade blade) {
        return "rotor_blade_" + blade.name().toLowerCase(java.util.Locale.ROOT);
    }
}

package com.mechanica.industrial.minecraft;

import com.mechanica.mechanical.grid.BeltKind;
import net.minecraft.world.item.Item;

/** Barra que liga dois cardas. */
public final class DriveshaftItem extends Item {
    private final BeltKind kind;

    public DriveshaftItem(BeltKind kind, Item.Properties properties) {
        super(properties);
        this.kind = kind;
    }

    public BeltKind kind() {
        return kind;
    }
}

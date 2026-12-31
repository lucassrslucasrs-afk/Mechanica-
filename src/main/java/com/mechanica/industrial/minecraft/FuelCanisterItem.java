package com.mechanica.industrial.minecraft;

import com.mechanica.thermal.combustion.FuelKind;
import com.mechanica.thermal.combustion.FuelSpec;
import net.minecraft.world.item.Item;

/** Galao de combustivel liquido para o motor montado: gasolina, diesel ou biocombustivel. */
public final class FuelCanisterItem extends Item {
    /** O que cabe num galao (kg). */
    public static final double KG = 3.0;
    private final FuelKind kind;

    public FuelCanisterItem(FuelKind kind, Item.Properties properties) {
        super(properties);
        this.kind = kind;
    }

    public FuelKind kind() {
        return kind;
    }

    public FuelSpec fuel() {
        return new FuelSpec(kind, KG * kind.heatingValueJPerKg());
    }
}

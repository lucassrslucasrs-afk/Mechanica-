package com.mechanica.storage.minecraft;

import com.mechanica.structures.selection.GridPos;
import net.minecraft.world.item.ItemStack;

/**
 * Um pacote num transportador.
 *
 * @param destination posto de abastecimento que o pediu; nulo se nao tem destino
 */
public record Cargo(ItemStack stack, GridPos destination) {
    Cargo withStack(ItemStack other) {
        return new Cargo(other, destination);
    }
}

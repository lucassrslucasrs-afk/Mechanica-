package com.mechanica.registry;

import com.mechanica.core.MechanicaConstants;
import com.mechanica.util.IdValidator;
import net.minecraft.resources.ResourceLocation;

/** Fabrica central de identificadores no namespace do mod. */
public final class Ids {
    private Ids() {}

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MechanicaConstants.MOD_ID, IdValidator.requireValidPath(path));
    }
}

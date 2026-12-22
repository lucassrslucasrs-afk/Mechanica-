package com.mechanica.registry;

import com.mechanica.core.MechanicaConstants;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Registro de menus. Conteudo e adicionado pelos modulos correspondentes. */
public final class ModMenus {
    private ModMenus() {}

    public static final DeferredRegister<MenuType<?>> REGISTER =
            DeferredRegister.create(Registries.MENU, MechanicaConstants.MOD_ID);
}

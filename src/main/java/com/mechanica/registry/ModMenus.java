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

    /** Estacao de engenharia da exoarmadura. */
    public static final net.neoforged.neoforge.registries.DeferredHolder<MenuType<?>, MenuType<com.mechanica.exoarmor.crafting.ExoStationMenu>> EXO_STATION =
            REGISTER.register("exo_station", () -> net.neoforged.neoforge.common.extensions.IMenuTypeExtension.create(com.mechanica.exoarmor.crafting.ExoStationMenu::new));

    /** Mochila Mecanica montada no peitoral. */
    public static final net.neoforged.neoforge.registries.DeferredHolder<MenuType<?>, MenuType<com.mechanica.backpack.minecraft.BackpackMenu>> BACKPACK =
            REGISTER.register("backpack", () -> net.neoforged.neoforge.common.extensions.IMenuTypeExtension.create(com.mechanica.backpack.minecraft.BackpackMenu::new));

    /** Estacao de Montagem Mecanica. */
    public static final net.neoforged.neoforge.registries.DeferredHolder<MenuType<?>, MenuType<com.mechanica.backpack.station.BackpackStationMenu>> BACKPACK_STATION =
            REGISTER.register("backpack_station", () -> net.neoforged.neoforge.common.extensions.IMenuTypeExtension.create(com.mechanica.backpack.station.BackpackStationMenu::new));

    /** Interface de expansao da mochila: baias de modulo shulker. */
    public static final net.neoforged.neoforge.registries.DeferredHolder<MenuType<?>, MenuType<com.mechanica.backpack.minecraft.BackpackExpansionMenu>> BACKPACK_EXPANSION =
            REGISTER.register("backpack_expansion", () -> net.neoforged.neoforge.common.extensions.IMenuTypeExtension.create(com.mechanica.backpack.minecraft.BackpackExpansionMenu::new));
}

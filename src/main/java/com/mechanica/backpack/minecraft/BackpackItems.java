package com.mechanica.backpack.minecraft;

import com.mechanica.registry.ModItems;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;

/** A mochila e as pecas dela, no registro de itens do mod. */
public final class BackpackItems {
    private BackpackItems() {}

    public static final DeferredItem<BackpackItem> BACKPACK = ModItems.REGISTER.registerItem("mechanical_backpack", BackpackItem::new, new Item.Properties());
    /** Quadro de aco com os suportes de modulo e a estrutura traseira dos propulsores. */
    public static final DeferredItem<Item> FRAME = ModItems.REGISTER.registerSimpleItem("backpack_frame");
    /** Compartimento de chapa com divisorias. */
    public static final DeferredItem<Item> COMPARTMENT = ModItems.REGISTER.registerSimpleItem("backpack_compartment");
    /** Painel de controle: tela, botoes e instrumentos (MK-II em diante). */
    public static final DeferredItem<Item> CONTROL_PANEL = ModItems.REGISTER.registerSimpleItem("backpack_control_panel");

    public static final DeferredItem<BackpackUpgradeItem> LANTERN = ModItems.REGISTER.registerItem("backpack_lantern",
            p -> new BackpackUpgradeItem(BackpackUpgradeItem.Kind.LANTERN, p), new Item.Properties());
    public static final DeferredItem<BackpackUpgradeItem> MAGNET = ModItems.REGISTER.registerItem("backpack_magnetizer",
            p -> new BackpackUpgradeItem(BackpackUpgradeItem.Kind.MAGNET, p), new Item.Properties());
    private static final java.util.Map<com.mechanica.backpack.energy.BackpackCell, DeferredItem<BackpackBatteryItem>> CELLS =
            new java.util.EnumMap<>(com.mechanica.backpack.energy.BackpackCell.class);

    static {
        for (com.mechanica.backpack.energy.BackpackCell c : com.mechanica.backpack.energy.BackpackCell.values()) {
            CELLS.put(c, ModItems.REGISTER.registerItem(c.id(), p -> new BackpackBatteryItem(c, p), new Item.Properties()));
        }
    }

    private static final java.util.Map<com.mechanica.backpack.propulsion.PropulsionKind, DeferredItem<BackpackPropulsionItem>> MODULES =
            new java.util.EnumMap<>(com.mechanica.backpack.propulsion.PropulsionKind.class);

    static {
        for (com.mechanica.backpack.propulsion.PropulsionKind k : com.mechanica.backpack.propulsion.PropulsionKind.values()) {
            MODULES.put(k, ModItems.REGISTER.registerItem(k.id(), p -> new BackpackPropulsionItem(k, p), new Item.Properties()));
        }
    }

    public static BackpackPropulsionItem module(com.mechanica.backpack.propulsion.PropulsionKind k) {
        return MODULES.get(k).get();
    }

    public static BackpackBatteryItem cell(com.mechanica.backpack.energy.BackpackCell c) {
        return CELLS.get(c).get();
    }

    /** Modulo de armazenamento shulker (27 espacos) e as duas pecas dificeis dele. */
    public static final DeferredItem<ShulkerModuleItem> SHULKER_MODULE = ModItems.REGISTER.registerItem("shulker_storage_module", ShulkerModuleItem::new,
            new Item.Properties().rarity(net.minecraft.world.item.Rarity.EPIC));
    public static final DeferredItem<Item> SHULKER_LATTICE = ModItems.REGISTER.registerSimpleItem("shulker_lattice", new Item.Properties().rarity(net.minecraft.world.item.Rarity.RARE));
    public static final DeferredItem<Item> DIMENSIONAL_CORE = ModItems.REGISTER.registerSimpleItem("dimensional_core",
            new Item.Properties().rarity(net.minecraft.world.item.Rarity.EPIC).fireResistant());

    /** Chamado no registro de itens: so garante que esta classe carregou a tempo. */
    public static void init() {}
}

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

    /** Chamado no registro de itens: so garante que esta classe carregou a tempo. */
    public static void init() {}
}

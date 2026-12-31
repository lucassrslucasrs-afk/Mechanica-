package com.mechanica.exoarmor.equipment;

import com.mechanica.exoarmor.core.ExoPiece;
import com.mechanica.registry.ModItems;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;

/** Os cinco itens da exoarmadura MK-I, no registro de itens do mod. */
public final class ExoItems {
    private ExoItems() {}

    public static final DeferredItem<ExoArmorItem> HELMET = armor(ExoPiece.HELMET);
    public static final DeferredItem<ExoArmorItem> CHESTPLATE = armor(ExoPiece.CHESTPLATE);
    public static final DeferredItem<ExoArmsItem> ARMS = ModItems.REGISTER.registerItem(ExoPiece.ARMS.id(), ExoArmsItem::new, new Item.Properties());
    public static final DeferredItem<ExoArmorItem> LEGGINGS = armor(ExoPiece.LEGGINGS);
    public static final DeferredItem<ExoArmorItem> BOOTS = armor(ExoPiece.BOOTS);

    private static DeferredItem<ExoArmorItem> armor(ExoPiece piece) {
        return ModItems.REGISTER.registerItem(piece.id(), p -> new ExoArmorItem(ExoArmorMaterials.MK1, piece, p), new Item.Properties());
    }

    /** Chamado no registro de itens: so garante que esta classe carregou a tempo. */
    public static void init() {}
}

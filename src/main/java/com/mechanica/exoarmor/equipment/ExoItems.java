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

    /** Ligas raras das geracoes MK-III e MK-IV: so saem da fundicao, quase no limite da temperatura dela. */
    public static final DeferredItem<Item> VERIDIUM_INGOT = ModItems.REGISTER.registerSimpleItem("veridium_ingot");
    public static final DeferredItem<Item> VERIDIUM_PLATE = ModItems.REGISTER.registerSimpleItem("veridium_plate");
    public static final DeferredItem<Item> ZENITHIUM_INGOT = ModItems.REGISTER.registerSimpleItem("zenithium_ingot", new Item.Properties().fireResistant());
    public static final DeferredItem<Item> ZENITHIUM_PLATE = ModItems.REGISTER.registerSimpleItem("zenithium_plate", new Item.Properties().fireResistant());
    /** Bateria quantica da MK-IV: monta no peitoral como as outras baterias. */
    public static final DeferredItem<Item> QUANTUM_CELL = ModItems.REGISTER.registerItem("exo_quantum_cell", ExoQuantumCellItem::new, new Item.Properties().stacksTo(1));

    private static final java.util.Map<com.mechanica.exoarmor.modules.ExoModule, DeferredItem<ExoPartItem>> MODULES = new java.util.EnumMap<>(com.mechanica.exoarmor.modules.ExoModule.class);
    private static final java.util.Map<com.mechanica.exoarmor.modules.ExoUpgrade, DeferredItem<ExoPartItem>> UPGRADES = new java.util.EnumMap<>(com.mechanica.exoarmor.modules.ExoUpgrade.class);

    static {
        for (com.mechanica.exoarmor.modules.ExoModule m : com.mechanica.exoarmor.modules.ExoModule.values()) {
            MODULES.put(m, ModItems.REGISTER.registerItem(m.id(), p -> new ExoPartItem(m, null, p), new Item.Properties()));
        }
        for (com.mechanica.exoarmor.modules.ExoUpgrade u : com.mechanica.exoarmor.modules.ExoUpgrade.values()) {
            UPGRADES.put(u, ModItems.REGISTER.registerItem(u.id(), p -> new ExoPartItem(null, u, p), new Item.Properties()));
        }
    }

    public static ExoPartItem module(com.mechanica.exoarmor.modules.ExoModule m) {
        return MODULES.get(m).get();
    }

    public static ExoPartItem upgrade(com.mechanica.exoarmor.modules.ExoUpgrade u) {
        return UPGRADES.get(u).get();
    }

    /** Chamado no registro de itens: so garante que esta classe carregou a tempo. */
    public static void init() {}
}

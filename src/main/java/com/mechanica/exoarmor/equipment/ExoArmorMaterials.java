package com.mechanica.exoarmor.equipment;

import com.mechanica.core.MechanicaConstants;
import com.mechanica.registry.ModItems;
import java.util.EnumMap;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Material da exoarmadura. A defesa do material e zero: a armadura e a resistencia de verdade saem do estado de cada peca
 * ({@link ExoStacks#refresh}), porque caem junto com a integridade. O material so da a textura, o som e o reparo.
 */
public final class ExoArmorMaterials {
    private ExoArmorMaterials() {}

    public static final DeferredRegister<ArmorMaterial> REGISTER = DeferredRegister.create(Registries.ARMOR_MATERIAL, MechanicaConstants.MOD_ID);

    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> MK1 = REGISTER.register("exo_mk1", () -> {
        EnumMap<ArmorItem.Type, Integer> defense = new EnumMap<>(ArmorItem.Type.class);
        for (ArmorItem.Type t : ArmorItem.Type.values()) {
            defense.put(t, 0);
        }
        return new ArmorMaterial(defense, 8, SoundEvents.ARMOR_EQUIP_NETHERITE, () -> Ingredient.of(ModItems.STEEL_PLATE.get()),
                List.of(new ArmorMaterial.Layer(ResourceLocation.fromNamespaceAndPath(MechanicaConstants.MOD_ID, "exo_mk1"))), 0.0F, 0.0F);
    });
}

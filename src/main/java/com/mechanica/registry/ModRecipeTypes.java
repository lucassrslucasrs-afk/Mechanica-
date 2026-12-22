package com.mechanica.registry;

import com.mechanica.core.MechanicaConstants;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Registro de tipos de receita industrial. Conteudo e adicionado pelos modulos correspondentes. */
public final class ModRecipeTypes {
    private ModRecipeTypes() {}

    public static final DeferredRegister<RecipeType<?>> REGISTER =
            DeferredRegister.create(Registries.RECIPE_TYPE, MechanicaConstants.MOD_ID);
}

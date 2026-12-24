package com.mechanica.showcase;

import com.mechanica.core.MechanicaConstants;
import java.util.List;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/** Abre receitas no JEI, para a foto. So e carregada com ele instalado. */
@JeiPlugin
public final class DuoRecipes implements IModPlugin {
    private static final List<String> ITEMS = List.of("steel_gear", "bearing", "iron_plate");
    private static IJeiRuntime runtime;

    @Override
    public ResourceLocation getPluginUid() {
        return ResourceLocation.fromNamespaceAndPath("mechanica_showcase", "recipes");
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime jei) {
        runtime = jei;
    }

    static void show(int which) {
        ItemStack item = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(MechanicaConstants.MOD_ID, ITEMS.get(which))));
        runtime.getRecipesGui().show(runtime.getJeiHelpers().getFocusFactory().createFocus(RecipeIngredientRole.OUTPUT, VanillaTypes.ITEM_STACK, item));
    }
}

package com.mechanica.industrial.minecraft;

import com.mechanica.industrial.processing.ProcessDefinition.Ingredient;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;

/** Receitas de maquina escritas para o jogador. */
final class RecipeText {
    private RecipeText() {}

    /** "4 Chapa de aco + 1 Haste". */
    static Component inputs(BatchMachineBlockEntity.Recipe recipe) {
        List<Ingredient> all = recipe.inputs();
        MutableComponent out = Component.empty();
        for (int i = 0; i < all.size(); i++) {
            String item = all.get(i).item();
            out.append(i == 0 ? "" : " + ").append(all.get(i).count() + " ")
                    .append(item.startsWith("#") ? Component.literal(item) : new ItemStack(ItemRefs.item(item), 1).getHoverName());
        }
        return out;
    }

    static Component outputs(BatchMachineBlockEntity.Recipe recipe) {
        MutableComponent out = Component.empty();
        for (int i = 0; i < recipe.products().size(); i++) {
            ItemStack stack = recipe.products().get(i);
            out.append(i == 0 ? "" : " + ").append(stack.getCount() + " ").append(stack.getHoverName());
            if (recipe.chances().get(i) < 1.0) {
                out.append(" (" + Math.round(100.0 * recipe.chances().get(i)) + "%)");
            }
        }
        return out;
    }
}

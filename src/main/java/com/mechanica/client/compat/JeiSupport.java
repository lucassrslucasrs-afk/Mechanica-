package com.mechanica.client.compat;

import com.mechanica.industrial.minecraft.MachineRecipes;
import com.mechanica.industrial.minecraft.MachineRecipes.Shown;
import com.mechanica.registry.Ids;
import com.mechanica.registry.ModBlocks;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

/** Mostra no JEI o que cada maquina faz. O JEI encontra esta classe pela anotacao; sem ele, ninguem a carrega. */
@JeiPlugin
public final class JeiSupport implements IModPlugin {
    private static final int SLOT = 18;
    private static final int COLUMNS = 3;
    private static final int WIDTH = 150;
    private static final int ARROW_X = COLUMNS * SLOT + 6;
    private static final int OUTPUT_X = WIDTH - COLUMNS * SLOT;
    private static final int TEXT = 0xFF404040;
    private static final int LINE = 10;

    private final Map<Block, RecipeType<Shown>> types = new LinkedHashMap<>();

    @Override
    public ResourceLocation getPluginUid() {
        return Ids.id("machines");
    }

    private static List<Block> machines() {
        List<Block> out = new ArrayList<>();
        ModBlocks.PROCESSING.values().forEach(b -> out.add(b.get()));
        ModBlocks.MACHINE_TOOLS.values().forEach(b -> out.add(b.get()));
        out.add(ModBlocks.CASTING_TABLE.get());
        out.add(ModBlocks.HEAT_TREATER.get());
        return out;
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        types.clear();
        IGuiHelper gui = registration.getJeiHelpers().getGuiHelper();
        for (Block machine : machines()) {
            RecipeType<Shown> type = new RecipeType<>(BuiltInRegistries.BLOCK.getKey(machine), Shown.class);
            types.put(machine, type);
            registration.addRecipeCategories(new MachineCategory(type, machine, gui));
        }
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        if (Minecraft.getInstance().level == null) {
            return;
        }
        MachineRecipes.of(Minecraft.getInstance().level.registryAccess()).forEach((machine, recipes) -> registration.addRecipes(types.get(machine), recipes));
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        types.forEach((machine, type) -> registration.addRecipeCatalyst(new ItemStack(machine), type));
    }

    /** Uma maquina: entradas, seta, saidas com a chance de cada uma. */
    private static final class MachineCategory implements IRecipeCategory<Shown> {
        private final RecipeType<Shown> type;
        private final Block machine;
        private final IDrawable icon;
        private final IDrawable slot;
        private final IDrawable arrow;

        MachineCategory(RecipeType<Shown> type, Block machine, IGuiHelper gui) {
            this.type = type;
            this.machine = machine;
            this.icon = gui.createDrawableIngredient(VanillaTypes.ITEM_STACK, new ItemStack(machine));
            this.slot = gui.getSlotDrawable();
            this.arrow = gui.getRecipeArrow();
        }

        @Override
        public RecipeType<Shown> getRecipeType() {
            return type;
        }

        @Override
        public Component getTitle() {
            return machine.getName();
        }

        @Override
        public IDrawable getIcon() {
            return icon;
        }

        @Override
        public int getWidth() {
            return WIDTH;
        }

        @Override
        public int getHeight() {
            return 2 * SLOT + LINE + 2;
        }

        @Override
        public void setRecipe(IRecipeLayoutBuilder builder, Shown recipe, IFocusGroup focuses) {
            for (int i = 0; i < recipe.inputs().size(); i++) {
                builder.addSlot(RecipeIngredientRole.INPUT, i % COLUMNS * SLOT + 1, i / COLUMNS * SLOT + 1).setBackground(slot, -1, -1).addItemStacks(recipe.inputs().get(i));
            }
            for (int i = 0; i < recipe.outputs().size(); i++) {
                double chance = recipe.chances().get(i);
                builder.addSlot(RecipeIngredientRole.OUTPUT, OUTPUT_X + i % COLUMNS * SLOT + 1, i / COLUMNS * SLOT + 1).setBackground(slot, -1, -1).addItemStack(recipe.outputs().get(i))
                        .addRichTooltipCallback((view, tooltip) -> {
                            if (chance < 1.0) {
                                tooltip.add(Component.translatable("jei.mechanica.chance", Math.round(100.0 * chance)));
                            }
                        });
            }
        }

        @Override
        public void draw(Shown recipe, IRecipeSlotsView slots, GuiGraphics g, double mouseX, double mouseY) {
            arrow.draw(g, ARROW_X, 1);
            if (recipe.note() != null) {
                g.drawString(Minecraft.getInstance().font, recipe.note(), 1, 2 * SLOT + 2, TEXT, false);
            }
        }
    }
}

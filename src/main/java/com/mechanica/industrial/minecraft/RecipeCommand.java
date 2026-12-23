package com.mechanica.industrial.minecraft;

import com.mechanica.industrial.machining.MachineTool;
import com.mechanica.industrial.processing.ProcessKind;
import com.mechanica.registry.ModBlocks;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.item.ItemArgument;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;

/** {@code /mechanica recipe [item]}: em que maquina um item e feito e para que serve. Qualquer jogador pode usar. */
final class RecipeCommand {
    private static final String KEY = "command.mechanica.recipe.";
    private static final String ITEM = "item";

    private RecipeCommand() {}

    static void register(CommandDispatcher<CommandSourceStack> dispatcher, CommandBuildContext context) {
        dispatcher.register(Commands.literal("mechanica").then(Commands.literal("recipe").executes(RecipeCommand::held)
                .then(Commands.argument(ITEM, ItemArgument.item(context)).executes(c -> show(c, ItemArgument.getItem(c, ITEM).getItem())))));
    }

    private static int held(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ItemStack stack = c.getSource().getPlayerOrException().getItemInHand(InteractionHand.MAIN_HAND);
        if (stack.isEmpty()) {
            c.getSource().sendFailure(Component.translatable(KEY + "hold"));
            return 0;
        }
        return show(c, stack.getItem());
    }

    private static int show(CommandContext<CommandSourceStack> c, Item item) {
        RegistryAccess access = c.getSource().getLevel().registryAccess();
        ItemStack wanted = new ItemStack(item, 1);
        List<Component> made = new ArrayList<>();
        Set<Item> uses = new LinkedHashSet<>();
        for (ProcessKind kind : ProcessKind.values()) {
            collect(ModBlocks.PROCESSING.get(kind).get().getName(), ProcessBook.of(access).recipes(kind), wanted, made, uses);
        }
        for (MachineTool tool : MachineTool.values()) {
            collect(ModBlocks.MACHINE_TOOLS.get(tool).get().getName(), MachiningBook.of(access).recipes(tool), wanted, made, uses);
        }
        MetallurgyBook.of(access).describe(wanted, made, uses);
        if (onBench(c, access, item)) {
            made.add(Component.translatable(KEY + "bench"));
        }
        if (made.isEmpty() && uses.isEmpty()) {
            c.getSource().sendFailure(Component.translatable(KEY + "none", wanted.getHoverName()));
            return 0;
        }
        if (!made.isEmpty()) {
            c.getSource().sendSuccess(() -> Component.translatable(KEY + "made", wanted.getHoverName()), false);
            made.forEach(line -> c.getSource().sendSuccess(() -> Component.literal("- ").append(line), false));
        }
        if (!uses.isEmpty()) {
            MutableComponent names = Component.empty();
            boolean first = true;
            for (Item use : uses) {
                names.append(first ? "" : ", ").append(new ItemStack(use, 1).getHoverName());
                first = false;
            }
            c.getSource().sendSuccess(() -> Component.translatable(KEY + "used", names), false);
        }
        return made.size() + uses.size();
    }

    private static void collect(Component machine, List<BatchMachineBlockEntity.Recipe> recipes, ItemStack wanted, List<Component> made, Set<Item> uses) {
        for (BatchMachineBlockEntity.Recipe r : recipes) {
            if (r.products().stream().anyMatch(p -> p.is(wanted.getItem()))) {
                made.add(line(machine, RecipeText.inputs(r), RecipeText.outputs(r)));
            }
            if (r.inputs().stream().anyMatch(i -> ItemRefs.matches(wanted, i.item()))) {
                r.products().forEach(p -> uses.add(p.getItem()));
            }
        }
    }

    static Component line(Component machine, Component inputs, Component outputs) {
        return Component.translatable(KEY + "line", machine, inputs, outputs);
    }

    static Component molten(Component material) {
        return Component.translatable(KEY + "molten", material);
    }

    private static boolean onBench(CommandContext<CommandSourceStack> c, RegistryAccess access, Item item) {
        for (RecipeHolder<?> r : c.getSource().getLevel().getRecipeManager().getRecipes()) {
            if (r.value().getResultItem(access).is(item)) {
                return true;
            }
        }
        return false;
    }
}

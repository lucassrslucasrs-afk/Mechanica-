package com.mechanica.backpack.minecraft;

import com.mechanica.backpack.BackpackGeneration;
import com.mechanica.backpack.BackpackLayout;
import com.mechanica.registry.ModDataComponents;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * A Mochila Mecanica solta. Sai da Estacao de Montagem Mecanica ja com a geracao gravada; vestido o peitoral da exoarmadura,
 * clique com ela na mao para encaixar nas costas. Leva os itens dentro quando e desmontada.
 */
public class BackpackItem extends Item {
    public BackpackItem(Item.Properties properties) {
        super(properties.stacksTo(1).fireResistant());
    }

    public static BackpackData data(ItemStack s) {
        return s.getOrDefault(ModDataComponents.BACKPACK.get(), BackpackData.NEW);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) {
            return BackpackEquipment.refusal(player, stack) == null ? InteractionResultHolder.success(stack) : InteractionResultHolder.fail(stack);
        }
        return BackpackEquipment.mount(player, stack) ? InteractionResultHolder.consume(stack) : InteractionResultHolder.fail(stack);
    }

    /** Mochila com itens nao entra em caixa de shulker nem em saco. */
    @Override
    public boolean canFitInsideContainerItems() {
        return false;
    }

    @Override
    public Component getName(ItemStack stack) {
        BackpackGeneration gen = data(stack).gen();
        return Component.translatable(getDescriptionId(stack)).append(" " + gen.label());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        BackpackData d = data(stack);
        tooltip.add(Component.translatable("backpack.mechanica.tip.used", d.used(), BackpackLayout.SIZE, Math.round(d.massKg() * 10) / 10.0).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("backpack.mechanica.tip.upgrades", d.gen().upgradeSlots()).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("backpack.mechanica.tip.chest", "MK-" + d.gen().chestGeneration()).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("backpack.mechanica.tip.mount").withStyle(ChatFormatting.DARK_GRAY));
    }
}

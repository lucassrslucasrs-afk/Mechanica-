package com.mechanica.world.delivery;

import com.mechanica.registry.ModDataComponents;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** Guia de transporte: usada, arruma um caixote com os itens da mochila; agachado, desiste do pedido. */
public final class WaybillItem extends Item {
    public WaybillItem(Item.Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        Waybill waybill = stack.get(ModDataComponents.WAYBILL.get());
        if (waybill == null) {
            return InteractionResultHolder.pass(stack);
        }
        if (player instanceof ServerPlayer server) {
            boolean mine = waybill.owner().equals(player.getUUID());
            player.displayClientMessage(player.isShiftKeyDown() && mine ? Deliveries.abandon(server, waybill.contract().id()) : Deliveries.pack(server, waybill), true);
        }
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, context, lines, flag);
        Waybill waybill = stack.get(ModDataComponents.WAYBILL.get());
        if (waybill != null) {
            Contract c = waybill.contract();
            lines.add(ContractText.cargo(c).copy().withStyle(ChatFormatting.GOLD));
            lines.add(Component.translatable("delivery.mechanica.to." + c.kind().name().toLowerCase(java.util.Locale.ROOT), c.x(), c.z()).withStyle(ChatFormatting.GRAY));
            lines.add(Component.translatable("delivery.mechanica.waybill." + c.kind().name().toLowerCase(java.util.Locale.ROOT)).withStyle(ChatFormatting.DARK_GRAY));
        }
    }
}

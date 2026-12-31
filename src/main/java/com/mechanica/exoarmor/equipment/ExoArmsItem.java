package com.mechanica.exoarmor.equipment;

import com.mechanica.exoarmor.core.ExoPiece;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * Bracadeiras mecanicas. O jogo so tem quatro espacos de armadura, entao elas se montam no peitoral, como os bracos de um
 * exoesqueleto de verdade saem da estrutura das costas: clicar com elas na mao estando com o peitoral vestido.
 */
public class ExoArmsItem extends Item {
    public ExoArmsItem(Item.Properties properties) {
        super(properties.stacksTo(1));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isShiftKeyDown() && !ExoStacks.parts(stack).isEmpty()) {
            if (!level.isClientSide) {
                ExoInstall.removeLast(player, stack, false);
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        if (!(chest.getItem() instanceof ExoArmorItem item) || item.piece() != ExoPiece.CHESTPLATE) {
            if (!level.isClientSide) {
                player.displayClientMessage(Component.translatable("exoarmor.mechanica.need_chest"), true);
            }
            return InteractionResultHolder.fail(stack);
        }
        if (ExoStacks.arms(chest) != null) {
            if (!level.isClientSide) {
                player.displayClientMessage(Component.translatable("exoarmor.mechanica.has_arms"), true);
            }
            return InteractionResultHolder.fail(stack);
        }
        if (!level.isClientSide) {
            ExoStacks.setArms(chest, ExoStacks.condition(stack));
            ExoInstall.moveArmsParts(stack, false, chest, true);
            stack.shrink(1);
            level.playSound(null, player.blockPosition(), SoundEvents.ARMOR_EQUIP_NETHERITE.value(), SoundSource.PLAYERS, 1.0F, 0.9F);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public Component getName(ItemStack stack) {
        return ExoArmorItem.name(this, stack, ExoStacks.gen(stack));
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return ExoStacks.condition(stack).integrity() < 1.0;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(13.0F * (float) ExoStacks.condition(stack).integrity());
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return Mth.hsvToRgb((float) ExoStacks.condition(stack).integrity() / 3.0F, 1.0F, 1.0F);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        ExoArmorItem.generation(ExoStacks.gen(stack), tooltip);
        ExoArmorItem.tooltip(ExoPiece.ARMS, ExoStacks.condition(stack), tooltip);
        ExoInstall.tooltip(ExoStacks.parts(stack), ExoPiece.ARMS, tooltip);
        tooltip.add(Component.translatable("exoarmor.mechanica.mount_arms").withStyle(net.minecraft.ChatFormatting.DARK_GRAY));
    }
}

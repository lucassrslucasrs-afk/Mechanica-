package com.mechanica.electrical.minecraft;

import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;

/**
 * Rolo de cabo aereo: clique num poste e depois em outro. Um rolo por vao; o vao maior e o do poste mais fraco. Agachado, tira
 * os cabos do poste clicado.
 */
public final class AerialCableItem extends Item {
    private static final String FIRST = "mechanica_span_first";
    /** O cabo pende: um pouco mais comprido que a distancia. */
    private static final double SAG = 1.03;

    public AerialCableItem(Item.Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        if (!(ctx.getLevel().getBlockState(ctx.getClickedPos()).getBlock() instanceof UtilityPoleBlock pole)) {
            return InteractionResult.PASS;
        }
        if (ctx.getLevel() instanceof ServerLevel level && ctx.getPlayer() instanceof Player player) {
            click(level, player, ctx.getItemInHand(), ctx.getClickedPos(), pole);
        }
        return InteractionResult.sidedSuccess(ctx.getLevel().isClientSide);
    }

    private static void click(ServerLevel level, Player player, ItemStack stack, BlockPos here, UtilityPoleBlock pole) {
        LevelWires wires = LevelWires.get(level);
        if (player.isShiftKeyDown()) {
            int n = wires.unspan(level, here);
            if (n > 0 && !player.hasInfiniteMaterials()) {
                ItemStack back = new ItemStack(stack.getItem(), n);
                if (!player.getInventory().add(back)) {
                    player.drop(back, false);
                }
            }
            stack.remove(DataComponents.CUSTOM_DATA);
            player.displayClientMessage(Component.translatable("renewable.mechanica.span.removed", n), true);
            return;
        }
        BlockPos first = first(stack);
        if (first == null || first.equals(here)) {
            CompoundTag root = new CompoundTag();
            root.putLong(FIRST, here.asLong());
            stack.set(DataComponents.CUSTOM_DATA, CustomData.of(root));
            player.displayClientMessage(Component.translatable("renewable.mechanica.span.first"), true);
            return;
        }
        stack.remove(DataComponents.CUSTOM_DATA);
        int reach = pole.reach();
        if (level.getBlockState(first).getBlock() instanceof UtilityPoleBlock other) {
            reach = Math.min(reach, other.reach());
        } else {
            player.displayClientMessage(Component.translatable("renewable.mechanica.span.gone"), true);
            return;
        }
        double meters = Math.sqrt(first.distSqr(here));
        if (meters > reach) {
            player.displayClientMessage(Component.translatable("renewable.mechanica.span.far", String.format(Locale.ROOT, "%.0f", meters), reach), true);
            return;
        }
        if (!wires.span(level, first, here, meters * SAG)) {
            player.displayClientMessage(Component.translatable("renewable.mechanica.span.already"), true);
            return;
        }
        stack.consume(1, player);
        level.playSound(null, here, SoundEvents.CHAIN_PLACE, SoundSource.BLOCKS, 1.0F, 1.1F);
        player.displayClientMessage(Component.translatable("renewable.mechanica.span.done", String.format(Locale.ROOT, "%.0f", meters)), true);
    }

    private static BlockPos first(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data == null || !data.copyTag().contains(FIRST) ? null : BlockPos.of(data.copyTag().getLong(FIRST));
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return first(stack) != null;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("renewable.mechanica.span.hint").withStyle(ChatFormatting.GRAY));
    }
}

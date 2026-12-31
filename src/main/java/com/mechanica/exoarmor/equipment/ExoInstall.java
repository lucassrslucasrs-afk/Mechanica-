package com.mechanica.exoarmor.equipment;

import com.mechanica.exoarmor.core.ExoPiece;
import com.mechanica.exoarmor.modules.ExoModule;
import com.mechanica.exoarmor.modules.ExoParts;
import com.mechanica.exoarmor.modules.ExoUpgrade;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;

/** Instala e tira modulos e componentes: confere a peca, o espaco e o limite de cada um. */
public final class ExoInstall {
    private ExoInstall() {}

    /** Onde algo pode entrar: a pilha da peca e se e o lado das bracadeiras do peitoral. */
    record Target(ItemStack stack, ExoPiece piece, boolean arms) {
        ExoParts parts() {
            return arms ? ExoStacks.armsParts(stack) : ExoStacks.parts(stack);
        }

        com.mechanica.exoarmor.core.ExoGeneration gen() {
            return arms ? ExoStacks.armsGen(stack) : ExoStacks.gen(stack);
        }
    }

    /** As pecas que o jogador tem para receber: as vestidas, e a da outra mao. */
    private static List<Target> targets(Player player, InteractionHand hand) {
        List<Target> out = new ArrayList<>();
        for (EquipmentSlot slot : new EquipmentSlot[] {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            add(out, player.getItemBySlot(slot));
        }
        add(out, player.getItemInHand(hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND));
        return out;
    }

    private static void add(List<Target> out, ItemStack stack) {
        if (stack.getItem() instanceof ExoArmorItem a) {
            out.add(new Target(stack, a.piece(), false));
            if (a.piece() == ExoPiece.CHESTPLATE && ExoStacks.arms(stack) != null) {
                out.add(new Target(stack, ExoPiece.ARMS, true));
            }
        } else if (stack.getItem() instanceof ExoArmsItem) {
            out.add(new Target(stack, ExoPiece.ARMS, false));
        }
    }

    /** Instala o modulo de um espaco do inventario (pela tela). */
    public static boolean installFromSlot(Player player, int slot) {
        if (slot < 0 || slot >= player.getInventory().getContainerSize()) {
            return false;
        }
        ItemStack stack = player.getInventory().getItem(slot);
        return stack.getItem() instanceof ExoPartItem && install(player, InteractionHand.MAIN_HAND, stack);
    }

    /** @return se instalou */
    public static boolean install(Player player, InteractionHand hand, ItemStack stack) {
        if (!(stack.getItem() instanceof ExoPartItem item)) {
            return false;
        }
        List<Target> targets = targets(player, hand);
        ExoParts.Problem why = null;
        List<ExoPiece> order = item.module() != null ? item.module().pieces() : List.of(item.upgrade().piece());
        for (ExoPiece piece : order) { // na ordem de preferencia do modulo
            for (Target t : targets) {
                if (t.piece() != piece) {
                    continue;
                }
                ExoParts parts = t.parts();
                ExoParts.Problem p = item.module() != null ? parts.check(piece, t.gen(), item.module()) : parts.check(piece, t.gen(), item.upgrade());
                if (p != null) {
                    why = why == null || p.ordinal() > why.ordinal() ? p : why;
                    continue;
                }
                ExoStacks.setParts(t.stack(), item.module() != null ? parts.with(item.module()) : parts.with(item.upgrade()), t.arms());
                String name = stack.getHoverName().getString();
                stack.shrink(1);
                player.level().playSound(null, player.blockPosition(), SoundEvents.SMITHING_TABLE_USE, SoundSource.PLAYERS, 0.8F, 1.3F);
                player.displayClientMessage(Component.translatable("exoarmor.mechanica.installed", name, Component.translatable("item.mechanica." + piece.id())), true);
                return true;
            }
        }
        String key = why == null ? "no_piece" : switch (why) {
            case WRONG_PIECE -> "no_piece";
            case FULL -> "full";
            case GENERATION -> "generation";
            case LIMIT, HAS_IT -> "has_it";
        };
        player.displayClientMessage(Component.translatable("exoarmor.mechanica.install." + key), true);
        return false;
    }

    /**
     * Tira o ultimo modulo (ou componente) da peca e devolve o item. Se for o armazenamento, os itens guardados caem no chao.
     *
     * @return se tirou algo
     */
    public static boolean removeLast(Player player, ItemStack stack, boolean arms) {
        ExoParts parts = arms ? ExoStacks.armsParts(stack) : ExoStacks.parts(stack);
        return apply(player, stack, arms, parts.removeLast());
    }

    /**
     * Tira um modulo ou componente escolhido de uma peca vestida (pela tela).
     *
     * @param code peca × 100 + posicao do modulo, ou peca × 100 + 50 + componente
     */
    public static boolean remove(Player player, int code) {
        int pieceIndex = code / 100;
        int rest = code % 100;
        if (pieceIndex < 0 || pieceIndex >= ExoPiece.values().length) {
            return false;
        }
        ExoPiece piece = ExoPiece.values()[pieceIndex];
        ItemStack stack = player.getItemBySlot(ExoStacks.slot(piece));
        boolean arms = piece == ExoPiece.ARMS;
        if (!(stack.getItem() instanceof ExoArmorItem a) || (arms ? ExoStacks.arms(stack) == null : a.piece() != piece)) {
            return false;
        }
        ExoParts parts = arms ? ExoStacks.armsParts(stack) : ExoStacks.parts(stack);
        ExoParts.Removal r;
        if (rest >= 50) {
            int u = rest - 50;
            r = u < ExoUpgrade.values().length && ExoUpgrade.values()[u].piece() == piece ? parts.removeUpgrade(ExoUpgrade.values()[u]) : null;
        } else {
            r = parts.removeModule(rest);
        }
        return apply(player, stack, arms, r);
    }

    private static boolean apply(Player player, ItemStack stack, boolean arms, ExoParts.Removal r) {
        if (r == null) {
            return false;
        }
        ExoStacks.setParts(stack, r.parts(), arms);
        if (r.module() == ExoModule.STORAGE && !arms) {
            ItemContainerContents held = stack.get(net.minecraft.core.component.DataComponents.CONTAINER);
            if (held != null) {
                held.nonEmptyItemsCopy().forEach(i -> give(player, i));
                stack.remove(net.minecraft.core.component.DataComponents.CONTAINER);
            }
        }
        if (r.module() == ExoModule.AUX_BATTERY && stack.getItem() instanceof ExoArmorItem a && a.piece() == ExoPiece.CHESTPLATE) {
            double cap = ExoStacks.loadoutOfChest(stack).auxCapacity();
            stack.set(com.mechanica.registry.ModDataComponents.EXO_AUX.get(), Math.min(ExoStacks.aux(stack), cap));
        }
        give(player, new ItemStack(r.module() != null ? ExoItems.module(r.module()) : ExoItems.upgrade(r.upgrade())));
        player.level().playSound(null, player.blockPosition(), SoundEvents.ARMOR_EQUIP_CHAIN.value(), SoundSource.PLAYERS, 1.0F, 1.4F);
        return true;
    }

    static void give(Player player, ItemStack item) {
        if (!player.getInventory().add(item)) {
            player.drop(item, false);
        }
    }

    /** Ao montar ou desmontar as bracadeiras: os modulos e a geracao delas vao junto. */
    static void moveArmsParts(ItemStack from, boolean fromArms, ItemStack to, boolean toArms) {
        ExoParts p = fromArms ? ExoStacks.armsParts(from) : ExoStacks.parts(from);
        com.mechanica.exoarmor.core.ExoGeneration g = fromArms ? ExoStacks.armsGen(from) : ExoStacks.gen(from);
        ExoStacks.setParts(from, ExoParts.EMPTY, fromArms);
        ExoStacks.setGen(from, com.mechanica.exoarmor.core.ExoGeneration.MK1, fromArms);
        ExoStacks.setParts(to, p, toArms);
        ExoStacks.setGen(to, g, toArms);
    }

    /** Descricao curta do que esta instalado, para a dica do item. */
    static void tooltip(ExoParts parts, ExoPiece piece, List<Component> tooltip) {
        if (parts.isEmpty()) {
            tooltip.add(Component.translatable("exoarmor.mechanica.slots_free", piece.moduleSlots()).withStyle(net.minecraft.ChatFormatting.DARK_GRAY));
            return;
        }
        tooltip.add(Component.translatable("exoarmor.mechanica.slots", parts.modules().size(), piece.moduleSlots()).withStyle(net.minecraft.ChatFormatting.GRAY));
        for (ExoModule m : parts.modules()) {
            tooltip.add(Component.literal(" + ").append(Component.translatable("item.mechanica." + m.id())).withStyle(net.minecraft.ChatFormatting.AQUA));
        }
        for (ExoUpgrade u : parts.upgrades()) {
            tooltip.add(Component.literal(" * ").append(Component.translatable("item.mechanica." + u.id())).withStyle(net.minecraft.ChatFormatting.YELLOW));
        }
    }
}

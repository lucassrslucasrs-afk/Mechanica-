package com.mechanica.exoarmor.equipment;

import com.mechanica.exoarmor.core.ExoCondition;
import com.mechanica.exoarmor.core.ExoPiece;
import com.mechanica.exoarmor.core.ExoWear;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * Capacete, peitoral, calcas ou botas da exoarmadura. Nao tem durabilidade do jogo: a integridade e o estado dos mecanismos
 * ficam no item e a peca nunca quebra, so perde protecao ate o minimo passivo.
 */
public class ExoArmorItem extends ArmorItem {
    private final ExoPiece piece;

    public ExoArmorItem(Holder<ArmorMaterial> material, ExoPiece piece, Item.Properties properties) {
        super(material, type(piece), properties.stacksTo(1).attributes(ExoStacks.modifiers(piece, ExoCondition.NEW, null)));
        this.piece = piece;
    }

    private static ArmorItem.Type type(ExoPiece piece) {
        return switch (piece) {
            case HELMET -> ArmorItem.Type.HELMET;
            case CHESTPLATE, ARMS -> ArmorItem.Type.CHESTPLATE;
            case LEGGINGS -> ArmorItem.Type.LEGGINGS;
            case BOOTS -> ArmorItem.Type.BOOTS;
        };
    }

    public ExoPiece piece() {
        return piece;
    }

    /** Agachado com o peitoral na mao: solta as bracadeiras montadas nele. Sem agachar, veste como qualquer armadura. */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (piece == ExoPiece.CHESTPLATE && player.isShiftKeyDown() && stack.has(com.mechanica.registry.ModDataComponents.BACKPACK.get())) { // a mochila por fora de tudo
            if (!level.isClientSide) {
                ItemStack pack = com.mechanica.backpack.minecraft.BackpackEquipment.unmount(stack);
                if (!player.getInventory().add(pack)) {
                    player.drop(pack, false);
                }
                level.playSound(null, player.blockPosition(), SoundEvents.ARMOR_EQUIP_LEATHER.value(), SoundSource.PLAYERS, 1.0F, 0.8F);
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
        if (piece == ExoPiece.CHESTPLATE && player.isShiftKeyDown() && ExoStacks.cell(stack) != null) {
            if (!level.isClientSide) {
                ItemStack battery = ExoBatteries.unpack(ExoStacks.cell(stack));
                ExoStacks.setCell(stack, null);
                if (!player.getInventory().add(battery)) {
                    player.drop(battery, false);
                }
                level.playSound(null, player.blockPosition(), SoundEvents.ARMOR_EQUIP_IRON.value(), SoundSource.PLAYERS, 1.0F, 1.2F);
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
        if (player.isShiftKeyDown() && !ExoStacks.parts(stack).isEmpty()) { // no peitoral: bateria, modulos, depois as bracadeiras (com os delas)
            if (!level.isClientSide) {
                ExoInstall.removeLast(player, stack, false);
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
        if (piece == ExoPiece.CHESTPLATE && player.isShiftKeyDown() && ExoStacks.arms(stack) != null) {
            if (!level.isClientSide) {
                ItemStack arms = new ItemStack(ExoItems.ARMS.get());
                ExoStacks.set(arms, ExoStacks.arms(stack));
                ExoInstall.moveArmsParts(stack, true, arms, false);
                ExoStacks.setArms(stack, null);
                if (!player.getInventory().add(arms)) {
                    player.drop(arms, false);
                }
                level.playSound(null, player.blockPosition(), SoundEvents.ARMOR_EQUIP_CHAIN.value(), SoundSource.PLAYERS, 1.0F, 0.8F);
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
        return super.use(level, player, hand);
    }

    /** O nome mostra a geracao: "Peitoral da exoarmadura MK-III". */
    @Override
    public Component getName(ItemStack stack) {
        return name(this, stack, ExoStacks.gen(stack));
    }

    static Component name(Item item, ItemStack stack, com.mechanica.exoarmor.core.ExoGeneration gen) {
        if (gen == com.mechanica.exoarmor.core.ExoGeneration.MK1) {
            return Component.translatable(item.getDescriptionId(stack));
        }
        String id = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item).getPath();
        return Component.translatable("exoarmor.mechanica.name." + id, gen.label());
    }

    /** Cada geracao tem a sua pintura: aco com cobre, cobre e azul, veridium verde, zenithium violeta. */
    @Override
    public net.minecraft.resources.ResourceLocation getArmorTexture(ItemStack stack, net.minecraft.world.entity.Entity entity, net.minecraft.world.entity.EquipmentSlot slot,
            ArmorMaterial.Layer layer, boolean innerModel) {
        return net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(com.mechanica.core.MechanicaConstants.MOD_ID,
                "textures/models/armor/exo_mk" + ExoStacks.gen(stack).level() + "_layer_" + (innerModel ? 2 : 1) + ".png");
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
        generation(ExoStacks.gen(stack), tooltip);
        tooltip(piece, ExoStacks.condition(stack), tooltip);
        ExoInstall.tooltip(ExoStacks.parts(stack), piece, tooltip);
        if (piece == ExoPiece.CHESTPLATE) {
            ExoCondition arms = ExoStacks.arms(stack);
            tooltip.add(arms == null ? Component.translatable("exoarmor.mechanica.no_arms").withStyle(ChatFormatting.DARK_GRAY)
                    : Component.translatable("exoarmor.mechanica.arms", Math.round(arms.integrity() * 100), Math.round(arms.mechanism() * 100)).withStyle(ChatFormatting.GRAY));
            com.mechanica.backpack.minecraft.BackpackData pack = stack.get(com.mechanica.registry.ModDataComponents.BACKPACK.get());
            if (pack != null) {
                tooltip.add(Component.translatable("backpack.mechanica.tip.mounted", pack.gen().label(), pack.used(), Math.round(pack.massKg())).withStyle(ChatFormatting.GRAY));
            }
            ExoCell cell = ExoStacks.cell(stack);
            tooltip.add(cell == null ? Component.translatable("exoarmor.mechanica.no_battery").withStyle(ChatFormatting.DARK_GRAY)
                    : Component.translatable("exoarmor.mechanica.battery", Component.translatable("block.mechanica." + com.mechanica.electrical.minecraft.BatteryBlock.id(cell.tier())),
                            Math.round(com.mechanica.electrical.storage.Battery.stateOfCharge(cell.tier().spec(), cell.state()) * 100), Math.round(cell.massKg())).withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.translatable("exoarmor.mechanica.flywheel", Math.round(ExoStacks.mech(stack).flywheel() / 1000.0),
                    Math.round(com.mechanica.exoarmor.mechanics.ExoFlywheel.CAPACITY / 1000.0)).withStyle(ChatFormatting.DARK_GRAY));
            tooltip.add(Component.translatable("exoarmor.mechanica.profile", Component.translatable("exoarmor.mechanica.profile." + ExoStacks.settings(stack).profile().id())).withStyle(ChatFormatting.DARK_GRAY));
        }
    }

    static void generation(com.mechanica.exoarmor.core.ExoGeneration g, List<Component> tooltip) {
        tooltip.add(Component.translatable("exoarmor.mechanica.gen." + g.level(), g.label()).withStyle(ChatFormatting.AQUA));
        if (g != com.mechanica.exoarmor.core.ExoGeneration.MK1) {
            tooltip.add(Component.translatable("exoarmor.mechanica.gen_stats", Math.round((g.armor() - 1) * 100), Math.round((g.torque() - 1) * 100),
                    Math.round((1 - g.mass()) * 100), Math.round(g.motorEfficiency() * 100)).withStyle(ChatFormatting.DARK_AQUA));
        }
    }

    static void tooltip(ExoPiece piece, ExoCondition c, List<Component> tooltip) {
        tooltip.add(Component.translatable("exoarmor.mechanica.integrity", Math.round(c.integrity() * 100)).withStyle(c.wrecked() ? ChatFormatting.RED : ChatFormatting.GRAY));
        tooltip.add(Component.translatable("exoarmor.mechanica.mechanism", Math.round(c.mechanism() * 100)).withStyle(c.seized() ? ChatFormatting.RED : ChatFormatting.GRAY));
        tooltip.add(Component.translatable("exoarmor.mechanica.specs", String.format(java.util.Locale.ROOT, "%.1f", ExoWear.armor(piece, c)), Math.round(piece.massKg()),
                piece.moduleSlots()).withStyle(ChatFormatting.DARK_GRAY));
        if (piece.damperJoules() > 0.0) {
            tooltip.add(Component.translatable("exoarmor.mechanica.damper", Math.round(piece.damperJoules() * c.mechanism())).withStyle(ChatFormatting.DARK_GRAY));
        }
    }
}

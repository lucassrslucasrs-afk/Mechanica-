package com.mechanica.exoarmor.equipment;

import com.mechanica.exoarmor.core.ExoPiece;
import com.mechanica.exoarmor.modules.ExoModule;
import com.mechanica.exoarmor.modules.ExoUpgrade;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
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
 * Um modulo universal ou um componente de peca. Clicar com ele na mao instala na exoarmadura vestida (ou na peca da outra
 * mao); agachar com a peca na mao tira o ultimo instalado.
 */
public class ExoPartItem extends Item {
    private final ExoModule module;
    private final ExoUpgrade upgrade;

    public ExoPartItem(ExoModule module, ExoUpgrade upgrade, Item.Properties properties) {
        super(properties.stacksTo(module != null ? 4 : 1));
        this.module = module;
        this.upgrade = upgrade;
    }

    public ExoModule module() {
        return module;
    }

    public ExoUpgrade upgrade() {
        return upgrade;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) {
            return InteractionResultHolder.success(stack);
        }
        return ExoInstall.install(player, hand, stack) ? InteractionResultHolder.consume(stack) : InteractionResultHolder.fail(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        List<ExoPiece> where = module != null ? module.pieces() : List.of(upgrade.piece());
        String pieces = where.stream().map(p -> Component.translatable("item.mechanica." + p.id()).getString()).collect(Collectors.joining(", "));
        String key = module != null ? module.id() : upgrade.id();
        tooltip.add(Component.translatable("exoarmor.mechanica.desc." + key).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("exoarmor.mechanica.fits", pieces).withStyle(ChatFormatting.DARK_GRAY));
        if (module != null) {
            tooltip.add(Component.translatable("exoarmor.mechanica.module_specs", String.format(Locale.ROOT, "%.0f", module.massKg()),
                    String.format(Locale.ROOT, "%.0f", module.watts()), module.maxPerPiece()).withStyle(ChatFormatting.DARK_GRAY));
        }
        tooltip.add(Component.translatable("exoarmor.mechanica.install_hint").withStyle(ChatFormatting.DARK_GRAY));
    }
}

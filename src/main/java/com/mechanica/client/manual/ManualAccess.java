package com.mechanica.client.manual;

import com.mechanica.progression.manual.Lesson;
import com.mechanica.progression.manual.ManualItem;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import org.lwjgl.glfw.GLFW;

/** Caminhos ate o manual: o livro, e a tecla, que abre a licao do bloco na mira, do item na mao ou do item sob o mouse. */
public final class ManualAccess {
    static final KeyMapping KEY = new KeyMapping("key.mechanica.manual", GLFW.GLFW_KEY_H, "key.categories.mechanica");

    private ManualAccess() {}

    public static void register(IEventBus modEventBus) {
        ManualItem.setOpener(() -> ManualScreen.open(null));
        modEventBus.addListener((RegisterKeyMappingsEvent e) -> e.register(KEY));
        modEventBus.addListener((RegisterClientReloadListenersEvent e) -> e.registerReloadListener(new ManualLibrary()));
        NeoForge.EVENT_BUS.addListener(ManualAccess::onTick);
        NeoForge.EVENT_BUS.addListener(ManualAccess::onKeyInScreen);
        NeoForge.EVENT_BUS.addListener(ManualAccess::onTooltip);
    }

    private static void onTick(ClientTickEvent.Post event) {
        Minecraft game = Minecraft.getInstance();
        boolean pressed = false;
        while (KEY.consumeClick()) {
            pressed = true;
        }
        if (!pressed || game.player == null || game.level == null || game.screen != null) {
            return;
        }
        Lesson seen = game.hitResult instanceof BlockHitResult hit ? ManualLibrary.about(game.level.getBlockState(hit.getBlockPos()).getBlock().asItem()) : null;
        ManualScreen.open(seen != null ? seen : ManualLibrary.about(game.player.getMainHandItem().getItem()));
    }

    private static void onKeyInScreen(ScreenEvent.KeyPressed.Pre event) {
        if (!KEY.matches(event.getKeyCode(), event.getScanCode()) || !(event.getScreen() instanceof AbstractContainerScreen<?> screen)
                || screen.children().stream().anyMatch(c -> c instanceof EditBox box && box.canConsumeInput())) { // escrevendo numa busca
            return;
        }
        Item under = screen.getSlotUnderMouse() == null ? null : screen.getSlotUnderMouse().getItem().getItem();
        Lesson lesson = under == null ? null : ManualLibrary.about(under);
        if (lesson != null) {
            ManualScreen.open(lesson);
            event.setCanceled(true);
        }
    }

    private static void onTooltip(ItemTooltipEvent event) {
        if (ManualLibrary.about(event.getItemStack().getItem()) != null) {
            event.getToolTip().add(Component.translatable("manual.mechanica.hint", KEY.getTranslatedKeyMessage()).withStyle(ChatFormatting.DARK_GRAY));
        }
    }
}

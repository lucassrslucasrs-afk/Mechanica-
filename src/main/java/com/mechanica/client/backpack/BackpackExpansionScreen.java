package com.mechanica.client.backpack;

import com.mechanica.backpack.BackpackLayout;
import com.mechanica.backpack.minecraft.BackpackExpansionMenu;
import com.mechanica.backpack.minecraft.ShulkerModuleItem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Interface de expansao: 10 baias de modulo shulker, um botao por baia para ver os 27 espacos dela, e o total guardado. */
public final class BackpackExpansionScreen extends AbstractContainerScreen<BackpackExpansionMenu> {
    private static final int STEEL = 0xFF5B6570;
    private static final int LIGHT = 0xFF97A3AF;
    private static final int DARK = 0xFF2C3238;
    private static final int SLOT = 0xFF8B8B8B;
    private static final int PURPLE = 0xFF8A5CC8;
    private static final int TEXT = 0xFFD6E4DC;
    private static final int DIM = 0xFF7F948C;
    private static final int BRASS = 0xFFD0A24A;
    private int seen = -1;

    public BackpackExpansionScreen(BackpackExpansionMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        imageWidth = BackpackExpansionMenu.WIDTH;
        imageHeight = BackpackExpansionMenu.HEIGHT;
        titleLabelX = 8;
        titleLabelY = 6;
        inventoryLabelX = 19;
        inventoryLabelY = BackpackExpansionMenu.INV_Y - 10;
    }

    private void click(int id) {
        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
    }

    @Override
    protected void init() {
        super.init();
        for (int i = 0; i < BackpackLayout.BAYS; i++) {
            int k = i;
            Button b = Button.builder(Component.literal(String.valueOf(i + 1)), btn -> click(k)).bounds(leftPos + 10 + i * 18, topPos + BackpackExpansionMenu.BAY_Y + 18, 16, 10).build();
            b.active = menu.page() != i;
            addRenderableWidget(b);
        }
        addRenderableWidget(Button.builder(Component.translatable("backpack.mechanica.expansion.back"), b -> click(BackpackExpansionMenu.BACK))
                .bounds(leftPos + imageWidth - 58, topPos + 4, 52, 11).build());
        seen = menu.page();
    }

    @Override
    protected void containerTick() {
        if (menu.page() != seen) {
            rebuildWidgets();
        }
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        super.render(g, mx, my, partial);
        renderTooltip(g, mx, my);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partial, int mx, int my) {
        int x = leftPos;
        int y = topPos;
        g.fill(x, y, x + imageWidth, y + imageHeight, STEEL);
        g.fill(x, y, x + imageWidth, y + 2, LIGHT);
        g.fill(x, y, x + 2, y + imageHeight, LIGHT);
        g.fill(x, y + imageHeight - 2, x + imageWidth, y + imageHeight, DARK);
        g.fill(x + imageWidth - 2, y, x + imageWidth, y + imageHeight, DARK);
        g.fill(x + 7, y + BackpackExpansionMenu.BAY_Y - 3, x + imageWidth - 7, y + BackpackExpansionMenu.BAY_Y + 30, DARK);
        for (Slot s : menu.slots) {
            if (!s.isActive()) {
                continue;
            }
            int sx = x + s.x;
            int sy = y + s.y;
            boolean bay = s.index < BackpackLayout.BAYS;
            boolean current = bay && s.index == menu.page();
            g.fill(sx - 1, sy - 1, sx + 17, sy + 17, current ? BRASS : bay ? PURPLE : DARK);
            g.fill(sx, sy, sx + 16, sy + 16, SLOT);
        }
        if (!menu.slots.get(BackpackLayout.BAYS).isActive()) { // sem modulo na baia escolhida
            g.fill(x + 18, y + BackpackExpansionMenu.VIEW_Y - 1, x + 18 + 164, y + BackpackExpansionMenu.VIEW_Y + 54, 0xFF3A434C);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mx, int my) {
        g.drawString(font, title, titleLabelX, titleLabelY, TEXT, false);
        g.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, TEXT, false);
        int modules = 0;
        for (int i = 0; i < BackpackLayout.BAYS; i++) {
            if (menu.slots.get(i).getItem().getItem() instanceof ShulkerModuleItem) {
                modules++;
            }
        }
        int y = BackpackExpansionMenu.VIEW_Y + 56;
        if (menu.generation() < BackpackLayout.BAY_GENERATION) {
            g.drawString(font, Component.translatable("backpack.mechanica.expansion.need_mk5"), 19, BackpackExpansionMenu.VIEW_Y + 20, 0xFFFF6A50, false);
        }
        ItemStack current = menu.slots.get(menu.page()).getItem();
        if (current.getItem() instanceof ShulkerModuleItem) {
            int items = 0;
            for (int i = 0; i < BackpackLayout.MODULE_SLOTS; i++) {
                items += menu.slots.get(BackpackLayout.BAYS + i).getItem().getCount();
            }
            g.drawString(font, Component.translatable("backpack.mechanica.expansion.module", menu.page() + 1, items, BackpackLayout.MODULE_ITEMS), 19, y, DIM, false);
        } else if (menu.generation() >= BackpackLayout.BAY_GENERATION) {
            g.drawString(font, Component.translatable("backpack.mechanica.expansion.empty_bay", menu.page() + 1), 19, BackpackExpansionMenu.VIEW_Y + 20, DIM, false);
        }
        Component total = Component.translatable("backpack.mechanica.expansion.total", modules, BackpackLayout.BAYS, modules * BackpackLayout.MODULE_SLOTS, modules * BackpackLayout.MODULE_ITEMS);
        g.drawString(font, total, (imageWidth - font.width(total)) / 2, BackpackExpansionMenu.VIEW_Y + 67, BRASS, false);
    }
}

package com.mechanica.client.backpack;

import com.mechanica.backpack.BackpackLayout;
import com.mechanica.backpack.minecraft.BackpackMenu;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/**
 * Tela da mochila, no mesmo aco da estacao da exoarmadura: compartimentos a esquerda com a cor e a letra da regra, melhorias
 * a direita (as que a geracao ainda nao liberou ficam trancadas) e, no alto, a geracao, a ocupacao e o peso.
 */
public final class BackpackScreen extends AbstractContainerScreen<BackpackMenu> {
    private static final int STEEL = 0xFF5B6570;
    private static final int LIGHT = 0xFF97A3AF;
    private static final int DARK = 0xFF2C3238;
    private static final int SLOT = 0xFF8B8B8B;
    private static final int BRASS = 0xFFD0A24A;
    private static final int TEXT = 0xFFD6E4DC;
    private static final int DIM = 0xFF3A434C;
    /** Cor de cada compartimento: combustivel, agua, energia, ferramentas, pecas. */
    private static final int[] SIDE = {0xFFC8642A, 0xFF3B7FD0, 0xFFE0C040, 0xFF9AA4AE, 0xFF7FA05A};
    private static final String[] LETTER = {"C", "A", "E", "F", "P"};

    public BackpackScreen(BackpackMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        imageWidth = BackpackMenu.WIDTH;
        imageHeight = BackpackMenu.HEIGHT;
        inventoryLabelX = BackpackMenu.MAIN_X;
        inventoryLabelY = BackpackMenu.INV_Y - 11;
        titleLabelX = 8;
        titleLabelY = 6;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        super.render(g, mx, my, partial);
        renderTooltip(g, mx, my);
        Slot s = hoveredSlot;
        if (s != null && !s.hasItem() && s.index < BackpackLayout.SIZE) {
            int i = s.getContainerSlot();
            switch (BackpackLayout.kind(i)) {
                case SIDE -> {
                    String id = BackpackLayout.compartment(i).id();
                    g.renderComponentTooltip(font, List.of(Component.translatable("backpack.mechanica.side." + id),
                            Component.translatable("backpack.mechanica.side." + id + ".rule").withStyle(net.minecraft.ChatFormatting.GRAY)), mx, my);
                }
                case UPGRADE -> g.renderComponentTooltip(font, List.of(BackpackLayout.unlocked(i, menu.generation())
                        ? Component.translatable("backpack.mechanica.upgrade_slot")
                        : Component.translatable("backpack.mechanica.upgrade_locked", i - BackpackLayout.FIRST_UPGRADE + 1)), mx, my);
                default -> {
                }
            }
        }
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
        // rebites
        for (int[] r : new int[][] {{4, 4}, {imageWidth - 6, 4}, {4, imageHeight - 6}, {imageWidth - 6, imageHeight - 6}}) {
            g.fill(x + r[0], y + r[1], x + r[0] + 2, y + r[1] + 2, BRASS);
        }
        // calhas dos compartimentos e das melhorias
        g.fill(x + BackpackMenu.SIDE_X - 3, y + BackpackMenu.MAIN_Y - 3, x + BackpackMenu.SIDE_X + 19, y + BackpackMenu.MAIN_Y + 5 * 18 + 1, DARK);
        g.fill(x + BackpackMenu.UPGRADE_X - 3, y + BackpackMenu.MAIN_Y - 3, x + BackpackMenu.UPGRADE_X + 19, y + BackpackMenu.MAIN_Y + 5 * 18 + 1, DARK);
        for (Slot s : menu.slots) {
            int sx = x + s.x;
            int sy = y + s.y;
            g.fill(sx - 1, sy - 1, sx + 17, sy + 17, DARK);
            if (s.index < BackpackLayout.SIZE && BackpackLayout.kind(s.getContainerSlot()) == BackpackLayout.Kind.SIDE) {
                int c = SIDE[s.getContainerSlot() - BackpackLayout.FIRST_SIDE];
                g.fill(sx - 1, sy - 1, sx + 17, sy + 17, c);
                g.fill(sx, sy, sx + 16, sy + 16, SLOT);
                if (!s.hasItem()) {
                    g.drawString(font, LETTER[s.getContainerSlot() - BackpackLayout.FIRST_SIDE], sx + 5, sy + 4, c & 0x88FFFFFF | 0x88000000, false);
                }
            } else if (s.index < BackpackLayout.SIZE && BackpackLayout.kind(s.getContainerSlot()) == BackpackLayout.Kind.UPGRADE) {
                boolean open = BackpackLayout.unlocked(s.getContainerSlot(), menu.generation());
                g.fill(sx - 1, sy - 1, sx + 17, sy + 17, open ? BRASS : DARK);
                g.fill(sx, sy, sx + 16, sy + 16, open ? SLOT : DIM);
                if (!open) { // trava
                    g.fill(sx + 5, sy + 7, sx + 11, sy + 12, 0xFF22282D);
                    g.fill(sx + 6, sy + 4, sx + 10, sy + 7, 0xFF22282D);
                }
            } else {
                g.fill(sx, sy, sx + 16, sy + 16, SLOT);
            }
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mx, int my) {
        g.drawString(font, title, titleLabelX, titleLabelY, TEXT, false);
        g.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, TEXT, false);
        int used = 0;
        double kg = menu.generation().frameKg();
        for (int i = 0; i < BackpackLayout.SIZE; i++) {
            var st = menu.slots.get(i).getItem();
            if (!st.isEmpty()) {
                used++;
                kg += BackpackLayout.KG_PER_FULL_STACK * Math.min(1.0, st.getCount() / (double) st.getMaxStackSize());
            }
        }
        Component info = Component.translatable("backpack.mechanica.info", used, BackpackLayout.SIZE, String.format(java.util.Locale.ROOT, "%.1f", kg));
        g.drawString(font, info, imageWidth - 8 - font.width(info), titleLabelY, BRASS, false);
    }
}

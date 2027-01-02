package com.mechanica.client.backpack;

import com.mechanica.backpack.BackpackLayout;
import com.mechanica.backpack.minecraft.BackpackMenu;
import java.util.List;
import com.mechanica.backpack.energy.BackpackLoad;
import com.mechanica.backpack.energy.BackpackSettings;
import com.mechanica.backpack.minecraft.BackpackCodecs;
import com.mechanica.backpack.minecraft.BackpackData;
import com.mechanica.backpack.minecraft.BackpackUpgradeItem;
import com.mechanica.registry.ModDataComponents;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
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

    private static final int GOOD = 0xFF6FE08A;
    private static final int BAD = 0xFFFF6A50;
    private static final int GLASS = 0xFF10191A;
    private String seen = "";

    private ItemStack chest() {
        return minecraft.player.getItemBySlot(EquipmentSlot.CHEST);
    }

    private BackpackSettings settings() {
        BackpackData d = chest().get(ModDataComponents.BACKPACK.get());
        return d == null ? BackpackSettings.DEFAULT : d.settings();
    }

    private BackpackCodecs.Status status() {
        return chest().getOrDefault(ModDataComponents.BACKPACK_STATUS.get(), BackpackCodecs.Status.OFF);
    }

    private boolean has(BackpackUpgradeItem.Kind kind) {
        for (int i = BackpackLayout.FIRST_UPGRADE; i < BackpackLayout.SIZE; i++) {
            if (menu.slots.get(i).getItem().getItem() instanceof BackpackUpgradeItem u && u.kind() == kind) {
                return true;
            }
        }
        return false;
    }

    private static Component t(String key, Object... args) {
        return Component.translatable("backpack.mechanica.panel." + key, args);
    }

    private void click(int id) {
        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
    }

    @Override
    protected void init() {
        super.init();
        addRenderableWidget(Button.builder(Component.translatable("backpack.mechanica.expansion.open"), b -> click(BackpackMenu.EXPANSION))
                .bounds(leftPos + BackpackMenu.MAIN_X + 100, topPos + BackpackMenu.INV_Y - 13, 62, 12).build());
        seen = signature();
        if (menu.generation().level() < 2) {
            return;
        }
        BackpackSettings s = settings();
        int x = leftPos + BackpackMenu.PANEL_X + 4;
        int y = topPos + 84;
        boolean lamp = has(BackpackUpgradeItem.Kind.LANTERN);
        boolean mag = has(BackpackUpgradeItem.Kind.MAGNET);
        Button mode = Button.builder(t("lantern." + s.lantern()), b -> click(BackpackMenu.LANTERN_MODE)).bounds(x, y, 60, 14).build();
        mode.active = lamp;
        addRenderableWidget(mode);
        Button level = Button.builder(Component.literal("☀" + s.lanternLevel()), b -> click(BackpackMenu.LANTERN_LEVEL)).bounds(x + 62, y, 28, 14).build();
        level.active = lamp;
        addRenderableWidget(level);
        Button magnet = Button.builder(t(s.magnet() ? "magnet.on" : "magnet.off"), b -> click(BackpackMenu.MAGNET)).bounds(x, y + 28, 90, 14).build();
        magnet.active = mag;
        addRenderableWidget(magnet);
        Button down = Button.builder(Component.literal("-"), b -> click(BackpackMenu.RADIUS_DOWN)).bounds(x, y + 44, 16, 14).build();
        Button up = Button.builder(Component.literal("+"), b -> click(BackpackMenu.RADIUS_UP)).bounds(x + 74, y + 44, 16, 14).build();
        down.active = mag;
        up.active = mag;
        addRenderableWidget(down);
        addRenderableWidget(up);
        addRenderableWidget(Button.builder(t(s.magnetFirst() ? "first.magnet" : "first.lantern"), b -> click(BackpackMenu.PRIORITY)).bounds(x, y + 72, 90, 14).build());
        ItemStack module = module();
        if (!module.isEmpty()) {
            var md = com.mechanica.backpack.minecraft.BackpackPropulsionItem.data(module);
            boolean hybrid = ((com.mechanica.backpack.minecraft.BackpackPropulsionItem) module.getItem()).kind() == com.mechanica.backpack.propulsion.PropulsionKind.HYBRID;
            addRenderableWidget(Button.builder(t(md.enabled() ? "thrust.on" : "thrust.off"), b -> click(BackpackMenu.THRUST_TOGGLE)).bounds(x, y + 100, hybrid ? 40 : 56, 14).build());
            addRenderableWidget(Button.builder(Component.literal(md.intensity() + "%"), b -> click(BackpackMenu.THRUST_INTENSITY)).bounds(x + (hybrid ? 42 : 58), y + 100, 32, 14).build());
            if (hybrid) {
                addRenderableWidget(Button.builder(Component.literal(md.electricFirst() ? "⚡" : "🔥"), b -> click(BackpackMenu.THRUST_PRIMARY)).bounds(x + 76, y + 100, 14, 14).build());
            }
        }
    }

    private ItemStack module() {
        for (int i = BackpackLayout.FIRST_UPGRADE; i < BackpackLayout.SIZE; i++) {
            ItemStack st = menu.slots.get(i).getItem();
            if (st.getItem() instanceof com.mechanica.backpack.minecraft.BackpackPropulsionItem && menu.slots.get(i).isActive()) {
                return st;
            }
        }
        return ItemStack.EMPTY;
    }

    private String signature() {
        StringBuilder b = new StringBuilder().append(settings()).append(menu.generation());
        ItemStack m = module();
        if (!m.isEmpty()) {
            var md = com.mechanica.backpack.minecraft.BackpackPropulsionItem.data(m);
            b.append(md.enabled()).append(md.intensity()).append(md.electricFirst());
        }
        for (int i = BackpackLayout.FIRST_UPGRADE; i < BackpackLayout.SIZE; i++) {
            b.append(menu.slots.get(i).getItem().getItem());
        }
        return b.toString();
    }

    @Override
    protected void containerTick() {
        if (!signature().equals(seen)) {
            rebuildWidgets();
        }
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
        int px = x + BackpackMenu.PANEL_X;
        g.fill(px, y + 15, px + 98, y + imageHeight - 6, DARK);
        g.fill(px + 2, y + 17, px + 96, y + 70, GLASS);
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
        g.drawString(font, info, BackpackMenu.PANEL_X - 8 - font.width(info), titleLabelY, BRASS, false);
        panel(g);
    }

    /** O painel eletrico: carga, consumo, sobrecarga, auxiliar e os rotulos dos controles. */
    private void panel(GuiGraphics g) {
        int x = BackpackMenu.PANEL_X + 5;
        int y = 20;
        if (menu.generation().level() < 2) {
            for (var line : font.split(t("no_electric"), 88)) {
                g.drawString(font, line, x, y, 0xFF7F948C, false);
                y += 10;
            }
            return;
        }
        BackpackCodecs.Status st = status();
        g.drawString(font, t("energy"), x, y, TEXT, false);
        double frac = st.capacity() <= 0.0F ? 0.0 : st.charge() / st.capacity();
        g.fill(x, y + 11, x + 88, y + 16, 0xFF1E3130);
        g.fill(x, y + 11, x + (int) (88 * frac), y + 16, frac > 0.2 ? GOOD : BAD);
        g.drawString(font, st.capacity() <= 0.0F ? t("no_battery") : Component.literal(Math.round(frac * 100) + "% · " + kj(st.charge())), x, y + 19, st.capacity() <= 0.0F ? BAD : TEXT, false);
        g.drawString(font, st.overload() ? t("overload") : t("watts", String.format(java.util.Locale.ROOT, "%.0f", st.watts())), x, y + 29, st.overload() ? BAD : BRASS, false);
        if (st.auxCapacity() > 0.0F) {
            g.drawString(font, t("aux", Math.round(100.0 * st.auxCharge() / st.auxCapacity())), x, y + 39, 0xFF7F948C, false);
        }
        BackpackSettings s = settings();
        boolean lampOn = (st.onMask() & BackpackLoad.LANTERN.bit()) != 0;
        boolean magOn = (st.onMask() & BackpackLoad.MAGNET.bit()) != 0;
        g.drawString(font, t("lantern", lampOn ? "●" : "○"), x - 1, 74, lampOn ? GOOD : TEXT, false);
        g.drawString(font, t("magnet", magOn ? "●" : "○"), x - 1, 102, magOn ? GOOD : TEXT, false);
        Component r = t("radius", s.magnetRadius());
        g.drawString(font, r, x + 45 - font.width(r) / 2, 131, TEXT, false);
        g.drawString(font, t("priority"), x - 1, 146, TEXT, false);
        ItemStack module = module();
        if (!module.isEmpty()) {
            var kind = ((com.mechanica.backpack.minecraft.BackpackPropulsionItem) module.getItem()).kind();
            g.drawString(font, Component.translatable("backpack.mechanica.thrust.kind." + kind.name().toLowerCase(java.util.Locale.ROOT)), x - 1, 174, BRASS, false);
        }
    }

    private static String kj(float j) {
        return j >= 1.0e6F ? String.format(java.util.Locale.ROOT, "%.2f MJ", j / 1.0e6F) : Math.round(j / 1000.0F) + " kJ";
    }
}

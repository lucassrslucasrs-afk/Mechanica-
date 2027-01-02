package com.mechanica.client.backpack;

import com.mechanica.backpack.BackpackGeneration;
import com.mechanica.backpack.minecraft.BackpackItem;
import com.mechanica.backpack.station.BackpackBlueprint;
import com.mechanica.backpack.station.BackpackStationBlockEntity;
import com.mechanica.backpack.station.BackpackStationMenu;
import com.mechanica.exoarmor.crafting.ExoBlueprint;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/** Tela da Estacao de Montagem Mecanica: montar a MK-I, evoluir a geracao, o andamento e o material que falta. */
public final class BackpackStationScreen extends AbstractContainerScreen<BackpackStationMenu> {
    private static final int STEEL = 0xFF5B6570;
    private static final int LIGHT = 0xFF97A3AF;
    private static final int DARK = 0xFF2C3238;
    private static final int GLASS = 0xFF10191A;
    private static final int BRASS = 0xFFD0A24A;
    private static final int TEXT = 0xFFD6E4DC;
    private static final int DIM = 0xFF7F948C;
    private static final int GOOD = 0xFF6FE08A;
    private static final int BAD = 0xFFFF6A50;
    private String seen = "";

    public BackpackStationScreen(BackpackStationMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        imageWidth = 176;
        imageHeight = 206;
        inventoryLabelX = 8;
        inventoryLabelY = 113;
        titleLabelX = 8;
        titleLabelY = 6;
    }

    private static Component t(String key, Object... args) {
        return Component.translatable("backpack.mechanica.station." + key, args);
    }

    private void click(int id) {
        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
    }

    @Override
    protected void init() {
        super.init();
        int x = leftPos + 64;
        int y = topPos + 17;
        boolean idle = menu.kind() == BackpackStationBlockEntity.Kind.NONE;
        ItemStack pack = menu.pack();
        Button build = Button.builder(t("build"), b -> click(BackpackStationMenu.BUILD)).bounds(x, y, 34, 14).build();
        build.active = idle && pack.isEmpty();
        addRenderableWidget(build);
        Button up = Button.builder(t("upgrade"), b -> click(BackpackStationMenu.UPGRADE)).bounds(x + 35, y, 34, 14).build();
        up.active = idle && pack.getItem() instanceof BackpackItem && BackpackItem.data(pack).gen().next() != null;
        addRenderableWidget(up);
        boolean module = pack.getItem() instanceof com.mechanica.backpack.minecraft.BackpackPropulsionItem;
        Button service = Button.builder(t("service"), b -> click(BackpackStationMenu.SERVICE)).bounds(x, y + 16, 52, 14).build();
        service.active = idle && module && com.mechanica.backpack.minecraft.BackpackPropulsionItem.data(pack).health() < 1.0
                || idle && module && Math.min(com.mechanica.backpack.minecraft.BackpackPropulsionItem.data(pack).wearA(), com.mechanica.backpack.minecraft.BackpackPropulsionItem.data(pack).wearB()) < 1.0;
        addRenderableWidget(service);
        Button stop = Button.builder(t("stop"), b -> click(BackpackStationMenu.STOP)).bounds(x + 54, y + 16, 52, 14).build();
        Button shulker = Button.builder(t("shulker"), b -> click(BackpackStationMenu.SHULKER)).bounds(x + 70, y, 36, 14).build();
        shulker.active = idle && pack.isEmpty();
        addRenderableWidget(shulker);
        stop.active = !idle;
        addRenderableWidget(stop);
        seen = signature();
    }

    private String signature() {
        ItemStack p = menu.pack();
        return menu.kind() + "|" + p.getItem() + "|" + (p.getItem() instanceof BackpackItem ? BackpackItem.data(p).generation() : 0)
                + "|" + (p.getItem() instanceof com.mechanica.backpack.minecraft.BackpackPropulsionItem ? com.mechanica.backpack.minecraft.BackpackPropulsionItem.data(p).wearA() : 0);
    }

    @Override
    protected void containerTick() {
        if (!signature().equals(seen)) {
            rebuildWidgets();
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
        g.fill(x + 62, y + 50, x + imageWidth - 5, y + 108, GLASS);
        for (var s : menu.slots) {
            g.fill(x + s.x - 1, y + s.y - 1, x + s.x + 17, y + s.y + 17, DARK);
            g.fill(x + s.x, y + s.y, x + s.x + 16, y + s.y + 16, 0xFF8B8B8B);
        }
        g.fill(x + 16, y + 22, x + 34, y + 23, BRASS);
    }

    private List<ExoBlueprint.Stage> stages() {
        if (menu.kind() == BackpackStationBlockEntity.Kind.SERVICE) {
            return BackpackStationBlockEntity.service(menu.pack());
        }
        if (menu.kind() == BackpackStationBlockEntity.Kind.SHULKER) {
            return BackpackStationBlockEntity.SHULKER_STAGES;
        }
        if (minecraft.level == null || menu.target() == 0) {
            return List.of();
        }
        var reg = BackpackStationBlockEntity.registry(minecraft.level);
        ResourceLocation id = BackpackStationBlockEntity.find(minecraft.level, menu.target());
        BackpackBlueprint b = id == null ? null : reg.get(id);
        return b == null ? List.of() : b.stages();
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mx, int my) {
        g.drawString(font, title, titleLabelX, titleLabelY, TEXT, false);
        g.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, DIM, false);
        int x = 65;
        int y = 53;
        ItemStack pack = menu.pack();
        if (menu.kind() == BackpackStationBlockEntity.Kind.NONE) {
            g.drawString(font, t("status." + menu.status().name().toLowerCase(Locale.ROOT)), x, y, menu.status() == BackpackStationBlockEntity.Status.DONE ? GOOD : DIM, false);
            if (pack.getItem() instanceof com.mechanica.backpack.minecraft.BackpackPropulsionItem) {
                var d = com.mechanica.backpack.minecraft.BackpackPropulsionItem.data(pack);
                g.drawString(font, t("condition", Math.round(d.wearA() * 100), Math.round(d.wearB() * 100)), x, y + 11, DIM, false);
            } else if (pack.getItem() instanceof BackpackItem) {
                BackpackGeneration next = BackpackItem.data(pack).gen().next();
                g.drawString(font, next == null ? t("max_gen") : t("next_gen", next.label()), x, y + 11, DIM, false);
            } else {
                g.drawString(font, t("hint"), x, y + 11, DIM, false);
            }
            return;
        }
        List<ExoBlueprint.Stage> stages = stages();
        String name = stages.isEmpty() || menu.stage() >= stages.size() ? "" : Component.translatable("exoarmor.mechanica.stage." + stages.get(menu.stage()).name()).getString();
        g.drawString(font, menu.kind() == BackpackStationBlockEntity.Kind.SERVICE ? t("job_service") : menu.kind() == BackpackStationBlockEntity.Kind.SHULKER ? t("job_shulker")
                : t("job", BackpackGeneration.of(menu.target()).label()), x, y, TEXT, false);
        g.drawString(font, font.plainSubstrByWidth(t("stage", menu.stage() + 1, Math.max(1, menu.stages()), name).getString(), 104), x, y + 10, BRASS, false);
        g.fill(x, y + 20, x + 104, y + 24, 0xFF1E3130);
        g.fill(x, y + 20, x + (int) (104 * menu.progress()), y + 24, GOOD);
        boolean waiting = menu.status() == BackpackStationBlockEntity.Status.NO_MATERIAL;
        g.drawString(font, waiting ? t("needs") : t("power", menu.watts()), x, y + 27, waiting ? BAD : menu.watts() > 0 ? TEXT : BAD, false);
        if (waiting && menu.stage() < stages.size()) {
            int row = 0;
            for (ExoBlueprint.Ingredient in : stages.get(menu.stage()).inputs()) {
                var item = BuiltInRegistries.ITEM.get(ResourceLocation.parse(in.item()));
                int lack = in.count() - menu.count(item);
                if (lack > 0 && row < 2) {
                    g.drawString(font, font.plainSubstrByWidth(lack + "× " + item.getDescription().getString(), 104), x, y + 37 + row * 9, BAD, false);
                    row++;
                }
            }
        }
    }
}

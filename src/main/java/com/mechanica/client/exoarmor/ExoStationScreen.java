package com.mechanica.client.exoarmor;

import com.mechanica.exoarmor.core.ExoCondition;
import com.mechanica.exoarmor.core.ExoGeneration;
import com.mechanica.exoarmor.core.ExoPiece;
import com.mechanica.exoarmor.core.ExoWear;
import com.mechanica.exoarmor.crafting.ExoBlueprint;
import com.mechanica.exoarmor.crafting.ExoService;
import com.mechanica.exoarmor.crafting.ExoStationBlockEntity;
import com.mechanica.exoarmor.crafting.ExoStationMenu;
import com.mechanica.exoarmor.equipment.ExoStacks;
import com.mechanica.exoarmor.modules.ExoModule;
import com.mechanica.exoarmor.modules.ExoParts;
import com.mechanica.exoarmor.modules.ExoUpgrade;
import java.util.ArrayList;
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

/** Tela da estacao de engenharia: construir, evoluir, consertar, calibrar, modulos e o diagnostico da peca. */
public final class ExoStationScreen extends AbstractContainerScreen<ExoStationMenu> {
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

    public ExoStationScreen(ExoStationMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        imageWidth = 232;
        imageHeight = 246;
        inventoryLabelX = 48;
        inventoryLabelY = 153;
        titleLabelX = 8;
        titleLabelY = 6;
    }

    private static Component t(String key, Object... args) {
        return Component.translatable("exoarmor.mechanica.station." + key, args);
    }

    private void click(int id) {
        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
    }

    @Override
    protected void init() {
        super.init();
        int x = leftPos + 70;
        int y = topPos + 17;
        boolean idle = menu.kind() == ExoStationBlockEntity.Kind.NONE;
        ItemStack piece = menu.pieceStack();
        for (ExoPiece p : ExoPiece.values()) {
            Button b = Button.builder(Component.translatable("exoarmor.mechanica.hud.piece." + p.name().toLowerCase(Locale.ROOT)), btn -> click(ExoStationMenu.BUILD + p.ordinal()))
                    .bounds(x + p.ordinal() * 31, y, 30, 13).build();
            b.active = idle && piece.isEmpty();
            addRenderableWidget(b);
        }
        boolean has = ExoStationBlockEntity.piece(piece) != null;
        Button up = Button.builder(t("upgrade"), btn -> click(ExoStationMenu.UPGRADE)).bounds(x, y + 15, 44, 13).build();
        up.active = idle && has && ExoStacks.gen(piece).next() != null;
        addRenderableWidget(up);
        Button rep = Button.builder(t("repair"), btn -> click(ExoStationMenu.REPAIR)).bounds(x + 45, y + 15, 56, 13).build();
        rep.active = idle && has && ExoStacks.condition(piece).integrity() < 1.0;
        addRenderableWidget(rep);
        Button cal = Button.builder(t("calibrate"), btn -> click(ExoStationMenu.CALIBRATE)).bounds(x + 102, y + 15, 52, 13).build();
        cal.active = idle && has && ExoStacks.condition(piece).mechanism() < 1.0;
        addRenderableWidget(cal);
        Button inst = Button.builder(t("install"), btn -> click(ExoStationMenu.INSTALL)).bounds(x, y + 30, 102, 13).build();
        inst.active = idle && has;
        addRenderableWidget(inst);
        Button stop = Button.builder(t("stop"), btn -> click(ExoStationMenu.STOP)).bounds(x + 104, y + 30, 50, 13).build();
        stop.active = !idle;
        addRenderableWidget(stop);
        if (has && idle) {
            ExoParts parts = ExoStacks.parts(piece);
            int row = 0;
            for (int i = 0; i < parts.modules().size() && row < 4; i++, row++) {
                int code = ExoStationMenu.REMOVE + i;
                addRenderableWidget(Button.builder(Component.literal("x"), btn -> click(code)).bounds(leftPos + 216, topPos + 120 + row * 9, 9, 9).build());
            }
            for (ExoUpgrade u : ExoUpgrade.values()) {
                if (parts.has(u) && row < 4) {
                    int code = ExoStationMenu.REMOVE_UPGRADE + u.ordinal();
                    addRenderableWidget(Button.builder(Component.literal("x"), btn -> click(code)).bounds(leftPos + 216, topPos + 120 + row * 9, 9, 9).build());
                    row++;
                }
            }
        }
        seen = signature();
    }

    private String signature() {
        ItemStack p = menu.pieceStack();
        return menu.kind() + "|" + p.getItem() + "|" + ExoStacks.parts(p) + "|" + ExoStacks.gen(p) + "|" + ExoStacks.condition(p);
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
        g.fill(x + 68, y + 62, x + imageWidth - 5, y + 106, GLASS);
        g.fill(x + 5, y + 108, x + imageWidth - 5, y + 151, GLASS);
        for (var s : menu.slots) {
            g.fill(x + s.x - 1, y + s.y - 1, x + s.x + 17, y + s.y + 17, DARK);
            g.fill(x + s.x, y + s.y, x + s.x + 16, y + s.y + 16, 0xFF8B8B8B);
        }
        g.fill(x + 16, y + 22, x + 34, y + 23, BRASS); // espaco da peca em latao
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mx, int my) {
        g.drawString(font, title, titleLabelX, titleLabelY, TEXT, false);
        g.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, DIM, false);
        int x = 71;
        int y = 64;
        ExoStationBlockEntity.Kind kind = menu.kind();
        List<ExoBlueprint.Stage> stages = stages();
        if (kind == ExoStationBlockEntity.Kind.NONE) {
            g.drawString(font, t("status." + menu.status().name().toLowerCase(Locale.ROOT)), x, y, menu.status() == ExoStationBlockEntity.Status.DONE ? GOOD : DIM, false);
            if (!menu.pieceStack().isEmpty() && ExoStationBlockEntity.piece(menu.pieceStack()) != null) {
                ExoGeneration next = ExoStacks.gen(menu.pieceStack()).next();
                g.drawString(font, next == null ? t("max_gen") : t("next_gen", next.label()), x, y + 11, DIM, false);
            } else {
                g.drawString(font, t("hint"), x, y + 11, DIM, false);
            }
        } else {
            String name = stages.isEmpty() || menu.stage() >= stages.size() ? "" : Component.translatable("exoarmor.mechanica.stage." + stages.get(menu.stage()).name()).getString();
            g.drawString(font, t("job." + kind.name().toLowerCase(Locale.ROOT), Component.translatable("exoarmor.mechanica.ui.piece." + menu.piece().name().toLowerCase(Locale.ROOT))), x, y, TEXT, false);
            g.drawString(font, t("stage", menu.stage() + 1, Math.max(1, menu.stages()), name), x, y + 9, BRASS, false);
            g.fill(x, y + 19, x + 150, y + 23, 0xFF1E3130);
            g.fill(x, y + 19, x + (int) (150 * menu.progress()), y + 23, GOOD);
            boolean waiting = menu.status() == ExoStationBlockEntity.Status.NO_MATERIAL;
            g.drawString(font, waiting ? t("needs") : t("power", menu.watts(), stages.isEmpty() || menu.stage() >= stages.size() ? 0 : Math.round(stages.get(menu.stage()).energyJoules() / 1000)),
                    x, y + 26, waiting ? BAD : menu.watts() > 0 ? TEXT : BAD, false);
            if (waiting && menu.stage() < stages.size()) {
                StringBuilder need = new StringBuilder();
                for (ExoBlueprint.Ingredient in : stages.get(menu.stage()).inputs()) {
                    var item = BuiltInRegistries.ITEM.get(ResourceLocation.parse(in.item()));
                    int lack = in.count() - menu.count(item);
                    if (lack > 0) {
                        need.append(lack).append("× ").append(item.getDescription().getString()).append("  ");
                    }
                }
                g.drawString(font, font.plainSubstrByWidth(need.toString(), 154), x, y + 35, BAD, false);
            }
        }
        diagnostics(g);
    }

    /** As etapas do trabalho atual, do registro que o servidor mandou. */
    private List<ExoBlueprint.Stage> stages() {
        ItemStack p = menu.pieceStack();
        return switch (menu.kind()) {
            case REPAIR -> List.of(ExoService.REPAIR.stage(ExoStacks.gen(p)));
            case CALIBRATE -> List.of(ExoService.CALIBRATE.stage(ExoStacks.gen(p)));
            case NONE -> List.of();
            default -> {
                List<ResourceLocation> ids = ExoStationMenu.ids(minecraft.level);
                int i = menu.blueprint();
                ExoBlueprint b = i < 0 || i >= ids.size() ? null : ExoStationBlockEntity.registry(minecraft.level).get(ids.get(i));
                yield b == null ? List.of() : b.stages();
            }
        };
    }

    private void diagnostics(GuiGraphics g) {
        ItemStack p = menu.pieceStack();
        ExoPiece piece = ExoStationBlockEntity.piece(p);
        int x = 8;
        int y = 111;
        if (piece == null) {
            g.drawString(font, t("no_piece"), x, y, DIM, false);
            return;
        }
        ExoGeneration gen = ExoStacks.gen(p);
        ExoCondition c = ExoStacks.condition(p);
        g.drawString(font, Component.translatable("exoarmor.mechanica.ui.piece." + piece.name().toLowerCase(Locale.ROOT)).getString() + " " + gen.label(), x, y, BRASS, false);
        g.drawString(font, t("integrity", Math.round(c.integrity() * 100)), x, y + 9, c.integrity() < 0.3 ? BAD : TEXT, false);
        g.drawString(font, t("mechanism", Math.round(c.mechanism() * 100)), x, y + 18, c.mechanism() < 0.3 ? BAD : TEXT, false);
        g.drawString(font, t("stats", String.format(Locale.ROOT, "%.1f", ExoWear.armor(piece, c) * gen.armor()), String.format(Locale.ROOT, "%.1f", piece.massKg() * gen.mass())), x, y + 27, DIM, false);
        ExoParts parts = ExoStacks.parts(p);
        List<String> rows = new ArrayList<>();
        for (ExoModule m : parts.modules()) {
            rows.add("+ " + Component.translatable("item.mechanica." + m.id()).getString().replaceFirst("^[^:]*: ", ""));
        }
        for (ExoUpgrade u : ExoUpgrade.values()) {
            if (parts.has(u)) {
                rows.add("* " + Component.translatable("item.mechanica." + u.id()).getString().replaceFirst("^[^:]*: ", ""));
            }
        }
        g.drawString(font, t("slots", parts.modules().size(), gen.slots(piece)), 130, y, DIM, false);
        for (int i = 0; i < rows.size() && i < 4; i++) {
            g.drawString(font, font.plainSubstrByWidth(rows.get(i), 82), 130, y + 9 + i * 9, TEXT, false);
        }
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        super.render(g, mx, my, partial);
        renderTooltip(g, mx, my);
    }
}

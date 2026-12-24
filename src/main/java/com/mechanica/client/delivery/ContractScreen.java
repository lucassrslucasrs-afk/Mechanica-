package com.mechanica.client.delivery;

import com.mechanica.client.gui.PanelScreen;
import com.mechanica.world.delivery.BoardView;
import com.mechanica.world.delivery.Contract;
import com.mechanica.world.delivery.ContractText;
import com.mechanica.world.delivery.DeliveryNetwork;
import com.mechanica.world.delivery.Ledger;
import com.mechanica.world.delivery.LodeKind;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

/** Quadro de contratos: os pedidos aceitos em cima, os oferecidos embaixo. */
public final class ContractScreen extends PanelScreen {
    private static final int WIDTH = 330;
    private static final int HEIGHT = 226;
    private static final int RULE = 21;
    private static final int ROW = 27;
    private static final int ICON = 20;
    private static final int BUTTON_WIDTH = 58;
    private static final int BUTTON_HEIGHT = 13;
    private static final int LIST_TOP = RULE + 6;

    private final BlockPos pos;
    private final BoardView view;

    private ContractScreen(BlockPos pos, BoardView view) {
        super(Component.translatable("block.mechanica.contract_board"), WIDTH, HEIGHT);
        this.pos = pos;
        this.view = view;
    }

    /** Resposta do servidor: abre, ou troca a que esta aberta. */
    public static void receive(DeliveryNetwork.View packet) {
        Minecraft.getInstance().setScreen(new ContractScreen(packet.pos(), packet.content()));
    }

    private int offersTop() {
        return top() + LIST_TOP + LINE + Math.max(1, view.active().size()) * ROW + 4;
    }

    @Override
    protected void init() {
        for (int i = 0; i < view.active().size(); i++) {
            button("drop", view.active().get(i).contract(), top() + LIST_TOP + LINE + i * ROW, false);
        }
        for (int i = 0; i < view.offers().size(); i++) {
            button("accept", view.offers().get(i), offersTop() + LINE + i * ROW, true).active = view.active().size() < Ledger.MAX_ACTIVE;
        }
    }

    private Button button(String text, Contract contract, int y, boolean accept) {
        return addRenderableWidget(Button.builder(Component.translatable("delivery.mechanica.button." + text), b -> PacketDistributor.sendToServer(new DeliveryNetwork.Choice(pos, contract.id(), accept)))
                .bounds(left() + WIDTH - PAD - BUTTON_WIDTH, y + 1, BUTTON_WIDTH, BUTTON_HEIGHT).build());
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(g, mouseX, mouseY, partialTick);
        frame(g, left(), top(), RULE);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        int x = left() + PAD;
        text(g, title, x, top() + 9, WIDTH / 2, BRASS);
        right(g, Component.translatable("delivery.mechanica.level", view.level(), view.toNext()).getString(), left() + WIDTH - PAD, top() + 9, DIM);
        int y = top() + LIST_TOP;
        text(g, Component.translatable("delivery.mechanica.active", view.active().size(), Ledger.MAX_ACTIVE), x, y, WIDTH, DIM);
        y += LINE;
        if (view.active().isEmpty()) {
            text(g, Component.translatable("delivery.mechanica.no_active"), x + ICON, y + 8, WIDTH - ICON - 2 * PAD, TEXT);
        }
        for (Ledger.Entry e : view.active()) {
            row(g, e.contract(), e.delivered(), x, y);
            y += ROW;
        }
        y = offersTop();
        text(g, Component.translatable("delivery.mechanica.offers"), x, y, WIDTH, DIM);
        y += LINE;
        if (view.offers().isEmpty()) {
            text(g, Component.translatable("delivery.mechanica.no_offers"), x + ICON, y + 8, WIDTH - ICON - 2 * PAD, TEXT);
        }
        for (Contract c : view.offers()) {
            row(g, c, 0, x, y);
            y += ROW;
        }
    }

    private void row(GuiGraphics g, Contract c, int delivered, int x, int y) {
        int wide = WIDTH - 2 * PAD - ICON - BUTTON_WIDTH - 4;
        g.fill(x, y, x + WIDTH - 2 * PAD, y + ROW - 2, GRID);
        g.renderItem(new ItemStack(ContractText.item(c)), x + 2, y + 4);
        text(g, ContractText.goods(c, delivered), x + ICON, y + 3, wide, TEXT);
        text(g, place(c), x + ICON, y + 14, wide, DIM);
        right(g, Component.translatable("delivery.mechanica.mass", Math.round(c.massKg())).getString(), x + WIDTH - 2 * PAD - 4, y + 16, TEXT);
    }

    /** Para onde levar ou, nas jazidas, onde buscar. */
    private Component place(Contract c) {
        double px = minecraft.player.getX();
        double pz = minecraft.player.getZ();
        if (c.kind() == Contract.Kind.VILLAGE) {
            return Component.translatable("delivery.mechanica.village_at", ContractText.where(c, px, pz));
        }
        return view.lode().isPresent() && view.offers().contains(c) ? Component.translatable("delivery.mechanica.lode_at", ContractText.place(view.lode().get().getX(), view.lode().get().getZ(), px, pz))
                : Component.translatable("delivery.mechanica.lode_here", Math.round(LodeKind.MASS_KG));
    }
}

package com.mechanica.client.automation;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

/**
 * Tela de instrumento ligada a um bloco: moldura de aco com chanfro como as janelas do jogo, visor escuro e detalhes em
 * latao. Pede dados ao servidor de tempos em tempos e se fecha se ele parar de responder.
 */
public abstract class InstrumentScreen extends Screen {
    protected static final int PAD = 8;
    protected static final int LINE = 11;
    private static final int REFRESH_TICKS = 10;
    /** Sem resposta por este tempo, o bloco sumiu ou ficou longe. */
    private static final int LOST_TICKS = 60;

    protected static final int STEEL = 0xFF5B6570;
    protected static final int STEEL_LIGHT = 0xFF97A3AF;
    protected static final int STEEL_DARK = 0xFF2C3238;
    protected static final int BRASS = 0xFFD0A24A;
    protected static final int GLASS = 0xFF10191A;
    protected static final int GRID = 0xFF1E3130;
    protected static final int SELECTED = 0xFF23403C;
    protected static final int TEXT = 0xFFD6E4DC;
    protected static final int DIM = 0xFF7F948C;
    protected static final int GOOD = 0xFF6FE08A;
    protected static final int BAD = 0xFFFF6A50;

    protected final BlockPos pos;
    private final int panelWidth;
    private final int panelHeight;
    private int age;
    private int sinceAnswer;

    protected InstrumentScreen(Component title, BlockPos pos, int panelWidth, int panelHeight) {
        super(title);
        this.pos = pos;
        this.panelWidth = panelWidth;
        this.panelHeight = panelHeight;
    }

    /** Pede dados novos. */
    protected abstract void refresh();

    /** Chegaram dados. */
    protected final void answered() {
        sinceAnswer = 0;
    }

    @Override
    public void tick() {
        if (++sinceAnswer > LOST_TICKS) {
            onClose();
        } else if (++age % REFRESH_TICKS == 0) {
            refresh();
        }
    }

    /** O mundo continua: o painel mostra o que acontece agora. */
    @Override
    public boolean isPauseScreen() {
        return false;
    }

    protected final int left() {
        return (width - panelWidth) / 2;
    }

    protected final int top() {
        return (height - panelHeight) / 2;
    }

    /** @param rule altura da linha de latao, a partir do topo */
    protected final void frame(GuiGraphics g, int x, int y, int rule) {
        g.fill(x, y, x + panelWidth, y + panelHeight, STEEL);
        g.fill(x, y, x + panelWidth, y + 2, STEEL_LIGHT);
        g.fill(x, y, x + 2, y + panelHeight, STEEL_LIGHT);
        g.fill(x, y + panelHeight - 2, x + panelWidth, y + panelHeight, STEEL_DARK);
        g.fill(x + panelWidth - 2, y, x + panelWidth, y + panelHeight, STEEL_DARK);
        g.fill(x + 5, y + 5, x + panelWidth - 5, y + panelHeight - 5, GLASS);
        g.fill(x + 5, y + rule, x + panelWidth - 5, y + rule + 1, BRASS);
        for (int cx : new int[] {x + 2, x + panelWidth - 4}) {
            for (int cy : new int[] {y + 2, y + panelHeight - 4}) {
                g.fill(cx, cy, cx + 2, cy + 2, BRASS);
            }
        }
    }

    /** Corta o que nao cabe. */
    protected final void text(GuiGraphics g, Component c, int x, int y, int maxWidth, int color) {
        g.drawString(font, font.plainSubstrByWidth(c.getString(), maxWidth), x, y, color, false);
    }

    protected final void right(GuiGraphics g, String s, int right, int y, int color) {
        g.drawString(font, s, right - font.width(s), y, color, false);
    }
}

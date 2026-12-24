package com.mechanica.client.automation;

import com.mechanica.client.gui.PanelScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

/**
 * Tela de instrumento ligada a um bloco. Pede dados ao servidor de tempos em tempos e se fecha se ele parar de responder.
 */
public abstract class InstrumentScreen extends PanelScreen {
    private static final int REFRESH_TICKS = 10;
    /** Sem resposta por este tempo, o bloco sumiu ou ficou longe. */
    private static final int LOST_TICKS = 60;

    protected final BlockPos pos;
    private int age;
    private int sinceAnswer;

    protected InstrumentScreen(Component title, BlockPos pos, int panelWidth, int panelHeight) {
        super(title, panelWidth, panelHeight);
        this.pos = pos;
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
}

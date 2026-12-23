package com.mechanica.automation.minecraft;

import com.mechanica.mechanical.grid.Transmission;
import com.mechanica.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.state.BlockState;

/** Embreagem: posicao 1 = engatada. Sem sinal fica engatada, entao um fio partido nao para a fabrica. */
public final class ClutchBlockEntity extends ShaftActuatorBlockEntity {
    private static final double TRAVEL_SECONDS = 0.25;

    public ClutchBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.CLUTCH.get(), pos, state, 1.0, TRAVEL_SECONDS);
    }

    private static boolean engaged(double position) {
        return position >= 0.5;
    }

    @Override
    protected Transmission transmission(double position) {
        return engaged(position) ? Transmission.DIRECT : Transmission.RELEASED;
    }

    @Override
    protected double commandFor(int signal) {
        return signal > 0 ? 0.0 : 1.0;
    }

    @Override
    protected double nextByHand(double target) {
        return engaged(target) ? 0.0 : 1.0;
    }

    @Override
    public Component report() {
        return Component.translatable(engaged(target()) ? "actuator.mechanica.clutch.engaged" : "actuator.mechanica.clutch.released", rpm(1.0));
    }
}

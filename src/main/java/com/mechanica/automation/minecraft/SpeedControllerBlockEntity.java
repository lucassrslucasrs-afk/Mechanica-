package com.mechanica.automation.minecraft;

import com.mechanica.automation.actuator.SpeedRatio;
import com.mechanica.mechanical.grid.Transmission;
import com.mechanica.registry.ModBlockEntities;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.state.BlockState;

/** Variador: cada nivel de redstone e uma marcha. */
public final class SpeedControllerBlockEntity extends ShaftActuatorBlockEntity {
    private static final double TRAVEL_SECONDS = 4.0;

    public SpeedControllerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SPEED_CONTROLLER.get(), pos, state, SpeedRatio.position(SpeedRatio.DIRECT_GEAR), TRAVEL_SECONDS);
    }

    @Override
    protected Transmission transmission(double position) {
        return SpeedRatio.transmission(position);
    }

    @Override
    protected double commandFor(int signal) {
        return SpeedRatio.position(signal);
    }

    /** Proxima marcha; depois da ultima volta a primeira. */
    @Override
    protected double nextByHand(double target) {
        return SpeedRatio.position((SpeedRatio.gear(target) + 1) % (SpeedRatio.LAST_GEAR + 1));
    }

    @Override
    public Component report() {
        int wanted = SpeedRatio.gear(target());
        return Component.translatable("actuator.mechanica.speed_controller", wanted,
                String.format(Locale.ROOT, "%.2f", SpeedRatio.ratio(wanted)), rpm(1.0), rpm(transmission(position()).ratio()));
    }
}

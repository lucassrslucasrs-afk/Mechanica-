package com.mechanica.automation.minecraft;

import com.mechanica.automation.actuator.GearboxKind;
import com.mechanica.automation.actuator.SpeedRatio;
import com.mechanica.mechanical.grid.Transmission;
import com.mechanica.registry.ModBlockEntities;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.state.BlockState;

/** Variador e caixas de marchas: cada nivel de redstone e uma marcha. */
public final class SpeedControllerBlockEntity extends ShaftActuatorBlockEntity {
    private static final double TRAVEL_SECONDS = 4.0;

    public SpeedControllerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SPEED_CONTROLLER.get(), pos, state, start(kind(state)), TRAVEL_SECONDS);
    }

    private static GearboxKind kind(BlockState state) {
        return state.getBlock() instanceof SpeedControllerBlock box ? box.kind() : GearboxKind.COMMON;
    }

    private static double start(GearboxKind kind) {
        return kind.stepless() ? SpeedRatio.position(SpeedRatio.DIRECT_GEAR) : (double) kind.direct() / (kind.ratios().size() - 1);
    }

    private GearboxKind kind() {
        return kind(getBlockState());
    }

    private int last() {
        return kind().stepless() ? SpeedRatio.LAST_GEAR : kind().ratios().size() - 1;
    }

    private int gear(double position) {
        return (int) Math.round(position * last());
    }

    private double ratio(int gear) {
        return kind().stepless() ? SpeedRatio.ratio(gear) : kind().ratios().get(gear);
    }

    @Override
    protected Transmission transmission(double position) {
        return kind().stepless() ? SpeedRatio.transmission(position) : new Transmission(ratio(gear(position)), kind().efficiency(), true);
    }

    @Override
    protected double commandFor(int signal) {
        return (double) Math.min(signal, last()) / last();
    }

    /** Proxima marcha; depois da ultima volta a primeira. */
    @Override
    protected double nextByHand(double target) {
        return (double) ((gear(target) + 1) % (last() + 1)) / last();
    }

    @Override
    public Component report() {
        int wanted = gear(target());
        return Component.translatable("actuator.mechanica.speed_controller", wanted,
                String.format(Locale.ROOT, "%.2f", ratio(wanted)), rpm(1.0), rpm(transmission(position()).ratio()));
    }
}

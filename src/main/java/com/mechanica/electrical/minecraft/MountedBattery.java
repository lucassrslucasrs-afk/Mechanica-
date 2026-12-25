package com.mechanica.electrical.minecraft;

import com.mechanica.data.DataCorruptionException;
import com.mechanica.electrical.storage.Battery;
import com.mechanica.electrical.storage.BatteryActivity;
import com.mechanica.electrical.storage.BatterySpec;
import com.mechanica.electrical.storage.BatteryState;
import com.mechanica.electrical.storage.BatteryStateNbt;
import com.mechanica.electrical.storage.BatteryStep;
import com.mechanica.electrical.storage.PortMode;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.state.BlockState;

/** Bateria a bordo de um veiculo montado: mora nos dados guardados do bloco, com as mesmas regras de quando esta no mundo. */
public final class MountedBattery {
    private final BatterySpec spec;
    private BatteryState state;
    private double watts;

    private MountedBattery(BatterySpec spec, BatteryState state) {
        this.spec = spec;
        this.state = state;
    }

    /** Nulo se nao e uma bateria, ou se os dados dela estao ilegiveis: fica intacta. */
    public static MountedBattery of(BlockState block, CompoundTag data) {
        if (!(block.getBlock() instanceof BatteryBlock battery) || data == null) {
            return null;
        }
        try {
            return new MountedBattery(battery.tier().spec(), BatteryStateNbt.load(data, BatteryBlockEntity.BATTERY, battery.tier().spec()));
        } catch (DataCorruptionException e) {
            return null;
        }
    }

    public double storedJoules() {
        return state.storedJoules();
    }

    public double capacityJoules() {
        return Battery.usableCapacityJoules(spec, state);
    }

    /** O que ela entrega agora (W); zero vazia, gasta, ou fria ou quente demais. */
    public double mostOut(double seconds) {
        return Math.min(Battery.maxDischargePower(spec, state), state.storedJoules() * spec.dischargeEfficiency() / seconds);
    }

    /** O que ela aceita agora (W). */
    public double mostIn() {
        return state.storedJoules() < capacityJoules() ? Battery.maxChargePower(spec, state) : 0.0;
    }

    /** @param asked W: positivo entrega, negativo carrega, zero so descansa */
    public void step(double asked, double ambientKelvin, double seconds) {
        BatteryStep step = Battery.step(spec, state, asked, PortMode.BIDIRECTIONAL, seconds, ambientKelvin, 0.0);
        state = step.newState();
        watts = step.acceptedPowerWatts();
    }

    /** O bloco com as barras e a luz de agora. */
    public BlockState show(BlockState block) {
        boolean stopped = Battery.maxDischargePower(spec, state) == 0.0;
        BatteryActivity activity = BatteryActivity.of(watts, spec.maxDischargePowerWatts(), stopped, block.getValue(BatteryBlock.LIGHT).activity());
        return block.setValue(BatteryBlock.CHARGE, BatteryBlock.bars(Battery.stateOfCharge(spec, state))).setValue(BatteryBlock.LIGHT, BatteryBlock.Light.of(activity));
    }

    public void save(CompoundTag data) {
        BatteryStateNbt.save(data, BatteryBlockEntity.BATTERY, state);
    }
}

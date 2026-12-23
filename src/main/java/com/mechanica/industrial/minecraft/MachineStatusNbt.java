package com.mechanica.industrial.minecraft;

import com.mechanica.api.machine.MachineTotals;
import com.mechanica.data.DataCorruptionException;
import com.mechanica.industrial.machine.MachineStatus;
import com.mechanica.materials.wear.WearStateNbt;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;

/** Persistencia de {@link MachineStatus} (usar dentro de PersistentBlockEntity). */
final class MachineStatusNbt {
    private static final String ON = "on";
    private static final String THROTTLE = "throttle";
    private static final String KELVIN = "kelvin";
    private static final String TRIPPED = "tripped";
    private static final String JOB = "job";
    private static final String PROGRESS = "progress_joules";
    private static final String WEAR = "wear";
    private static final String RECEIVED = "received_joules";
    private static final String USEFUL = "useful_joules";
    private static final String JOBS = "jobs";

    private MachineStatusNbt() {}

    static void save(CompoundTag tag, String key, MachineStatus s) {
        CompoundTag t = new CompoundTag();
        t.putBoolean(ON, s.on());
        t.putDouble(THROTTLE, s.throttle());
        t.putDouble(KELVIN, s.kelvin());
        t.putBoolean(TRIPPED, s.tripped());
        t.putString(JOB, s.job());
        t.putDouble(PROGRESS, s.progressJoules());
        WearStateNbt.save(t, WEAR, s.wear());
        t.putDouble(RECEIVED, s.totals().receivedJoules());
        t.putDouble(USEFUL, s.totals().usefulJoules());
        t.putLong(JOBS, s.totals().jobs());
        tag.put(key, t);
    }

    static MachineStatus load(CompoundTag tag, String key) throws DataCorruptionException {
        if (!tag.contains(key, Tag.TAG_COMPOUND)) {
            throw new DataCorruptionException("Estado de maquina ausente: '" + key + "'");
        }
        CompoundTag t = tag.getCompound(key);
        return MachineStatus.fromStored(t.getBoolean(ON), t.getDouble(THROTTLE), t.getDouble(KELVIN), t.getBoolean(TRIPPED), t.getString(JOB),
                t.getDouble(PROGRESS), WearStateNbt.load(t, WEAR)).withTotals(totals(t));
    }

    /** Ausente em mundos salvos antes do Modulo 45: comeca do zero. */
    private static MachineTotals totals(CompoundTag t) throws DataCorruptionException {
        try {
            return new MachineTotals(t.getDouble(RECEIVED), t.getDouble(USEFUL), t.getLong(JOBS));
        } catch (IllegalArgumentException e) {
            throw new DataCorruptionException(e.getMessage());
        }
    }
}

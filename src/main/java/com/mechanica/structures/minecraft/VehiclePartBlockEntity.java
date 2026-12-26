package com.mechanica.structures.minecraft;

import com.mechanica.registry.ModBlockEntities;
import com.mechanica.structures.vehicle.Damper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Existe para o jogo desenhar a peca que se mexe; numa roda, guarda tambem o desgaste das pecas dela, e num compressor, o ar. */
public final class VehiclePartBlockEntity extends BlockEntity {
    static final String WEAR = "tire_wear";
    static final String SPRING_WEAR = "spring_wear";
    static final String DAMPER_WEAR = "damper_wear";
    static final String AIR = "air";
    private static final String DAMPER = "damper";
    private static final String SETTING = "damper_setting";

    private double wear;
    private double springWear;
    private double damperWear;
    private double air;
    private Damper damper;
    private int setting = 1;

    public VehiclePartBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.VEHICLE_PART.get(), pos, state);
    }

    /** Do pneu, de 0 a 1. */
    double wear() {
        return wear;
    }

    void setWear(double value) {
        wear = value;
        setChanged();
    }

    double springWear() {
        return springWear;
    }

    void setSpringWear(double value) {
        springWear = value;
        setChanged();
    }

    double damperWear() {
        return damperWear;
    }

    /** O encaixado; um comum se os dados dele se perderam. */
    Damper damper() {
        return damper == null ? Damper.CONVENTIONAL : damper;
    }

    int setting() {
        return setting;
    }

    /** @param now nulo se saiu */
    void setDamper(Damper now, double value, int adjust) {
        damper = now;
        damperWear = value;
        setting = adjust;
        setChanged();
    }

    /** De 0 a 1; o que estiver estragado conta como novo ou vazio. */
    static double read(CompoundTag tag, String key) {
        double value = tag == null ? 0.0 : tag.getDouble(key);
        return value >= 0.0 && value <= 1.0 ? value : 0.0;
    }

    static Damper damper(CompoundTag tag) {
        String name = tag == null ? "" : tag.getString(DAMPER);
        for (Damper d : Damper.values()) {
            if (d.name().equals(name)) {
                return d;
            }
        }
        return Damper.CONVENTIONAL;
    }

    static int setting(CompoundTag tag) {
        int value = tag == null || !tag.contains(SETTING) ? 1 : tag.getInt(SETTING);
        return value >= 0 && value < Damper.SETTINGS ? value : 1;
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        wear = read(tag, WEAR);
        springWear = read(tag, SPRING_WEAR);
        damperWear = read(tag, DAMPER_WEAR);
        air = read(tag, AIR);
        damper = tag.contains(DAMPER) ? damper(tag) : null;
        setting = setting(tag);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        put(tag, WEAR, wear);
        put(tag, SPRING_WEAR, springWear);
        put(tag, DAMPER_WEAR, damperWear);
        put(tag, AIR, air);
        if (damper != null) {
            tag.putString(DAMPER, damper.name());
            tag.putInt(SETTING, setting);
        }
    }

    private static void put(CompoundTag tag, String key, double value) {
        if (value > 0.0) {
            tag.putDouble(key, value);
        }
    }
}

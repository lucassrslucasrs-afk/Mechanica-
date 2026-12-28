package com.mechanica.structures.minecraft;

import com.mechanica.registry.ModBlockEntities;
import com.mechanica.structures.vehicle.Brake;
import com.mechanica.structures.vehicle.Damper;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.Block;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Existe para o jogo desenhar a peca que se mexe; numa roda, guarda tambem o desgaste das pecas dela, num compressor, o ar, e num reservatorio, o oleo. */
public final class VehiclePartBlockEntity extends BlockEntity {
    static final String WEAR = "tire_wear";
    static final String SPRING_WEAR = "spring_wear";
    static final String DAMPER_WEAR = "damper_wear";
    static final String AIR = "air";
    static final String BRAKE_WEAR = "brake_wear";
    /** Partes de um reservatorio cheio, e sujeira. */
    static final String OIL = "oil";
    static final String DIRT = "oil_dirt";
    static final String PARKED = "parked";
    private static final String BRAKE = "brake";
    private static final String PARKING = "parking_brake";
    /** Em {@link #brakes}, o bit do freio de estacionamento. */
    private static final int HAND = 8;
    private static final String DAMPER = "damper";
    private static final String SETTING = "damper_setting";

    private double wear;
    private double springWear;
    private double damperWear;
    private double air;
    private Damper damper;
    private Brake brake;
    private double brakeWear;
    private boolean parking;
    private double parked;
    private double oil;
    private double dirt;
    private int setting = 1;

    public VehiclePartBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.VEHICLE_PART.get(), pos, state);
    }

    double oil() {
        return oil;
    }

    double dirt() {
        return dirt;
    }

    void setOil(double part, double soiled) {
        oil = Math.clamp(part, 0.0, 1.0);
        dirt = Math.clamp(soiled, 0.0, 1.0);
        setChanged();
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

    /** Freio encaixado, ou nulo. */
    Brake brake() {
        return brake;
    }

    double brakeWear() {
        return brakeWear;
    }

    boolean parking() {
        return parking;
    }

    /** @param service nulo se saiu */
    void setBrakes(Brake service, double value, boolean hand) {
        brake = service;
        brakeWear = value;
        parking = hand;
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    /** Os freios da roda num numero so, para desenhar: ver {@link #brakes(CompoundTag)}. */
    public int brakes() {
        return bits(brake, parking);
    }

    static Brake brake(CompoundTag tag) {
        String name = tag == null ? "" : tag.getString(BRAKE);
        for (Brake b : Brake.values()) {
            if (b.name().equals(name) && b != Brake.PARKING) {
                return b;
            }
        }
        return null;
    }

    static boolean parking(CompoundTag tag) {
        return tag != null && tag.getBoolean(PARKING);
    }

    private static int bits(Brake service, boolean hand) {
        return (service == null ? 0 : service.ordinal() + 1) | (hand ? HAND : 0);
    }

    /** Zero sem nenhum. */
    static int brakes(CompoundTag tag) {
        return bits(brake(tag), parking(tag));
    }

    /** O freio de um numero de {@link #brakes}, ou nulo. */
    public static Brake service(int bits) {
        int n = bits & HAND - 1;
        return n == 0 || n > Brake.values().length ? null : Brake.values()[n - 1];
    }

    public static boolean hand(int bits) {
        return (bits & HAND) != 0;
    }

    /** So o que se ve de longe. */
    static CompoundTag visible(CompoundTag tag) {
        if (brakes(tag) == 0) {
            return null;
        }
        CompoundTag out = new CompoundTag();
        write(out, brake(tag), parking(tag));
        return out;
    }

    private static void write(CompoundTag tag, Brake service, boolean hand) {
        if (service != null) {
            tag.putString(BRAKE, service.name());
        }
        if (hand) {
            tag.putBoolean(PARKING, true);
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        write(tag, brake, parking);
        return tag;
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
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
        brake = brake(tag);
        brakeWear = read(tag, BRAKE_WEAR);
        parking = parking(tag);
        parked = read(tag, PARKED);
        oil = read(tag, OIL);
        dirt = read(tag, DIRT);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        put(tag, WEAR, wear);
        put(tag, SPRING_WEAR, springWear);
        put(tag, DAMPER_WEAR, damperWear);
        put(tag, AIR, air);
        put(tag, BRAKE_WEAR, brakeWear);
        put(tag, PARKED, parked);
        put(tag, OIL, oil);
        put(tag, DIRT, dirt);
        write(tag, brake, parking);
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

package com.mechanica.structures.minecraft;

import com.mechanica.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Existe para o jogo desenhar a peca que se mexe; numa roda, guarda tambem o desgaste do pneu. */
public final class VehiclePartBlockEntity extends BlockEntity {
    static final String WEAR = "tire_wear";

    private double wear;

    public VehiclePartBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.VEHICLE_PART.get(), pos, state);
    }

    /** De 0 a 1. */
    double wear() {
        return wear;
    }

    void setWear(double value) {
        wear = value;
        setChanged();
    }

    /** O que estiver estragado conta como pneu novo. */
    static double read(CompoundTag tag) {
        double value = tag == null ? 0.0 : tag.getDouble(WEAR);
        return value >= 0.0 && value <= 1.0 ? value : 0.0;
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        wear = read(tag);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (wear > 0.0) {
            tag.putDouble(WEAR, wear);
        }
    }
}

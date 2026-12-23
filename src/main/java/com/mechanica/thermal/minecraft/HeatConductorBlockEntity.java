package com.mechanica.thermal.minecraft;

import com.mechanica.api.sensor.IMeasurable;
import com.mechanica.api.sensor.Quantity;
import com.mechanica.config.MechanicaConfig;
import com.mechanica.data.DataCorruptionException;
import com.mechanica.data.PersistentBlockEntity;
import com.mechanica.data.migration.MigrationChain;
import com.mechanica.physics.units.Temperature;
import com.mechanica.registry.ModBlockEntities;
import com.mechanica.thermal.grid.HeatGrid;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.state.BlockState;

/** Condutor de calor. APROXIMACAO: conduz como um tubo de calor, muito melhor que uma barra de cobre. */
public final class HeatConductorBlockEntity extends PersistentBlockEntity implements IMeasurable {
    private static final MigrationChain<CompoundTag> MIGRATIONS = MigrationChain.<CompoundTag>builder(1).build();
    private static final HeatGrid.Cell PIPE = new HeatGrid.Cell(8_000.0, 3_000.0, 0.5);

    private final HeatCell heat = new HeatCell(PIPE, MechanicaConfig.serverSettings().ambientTemperatureKelvin());

    public HeatConductorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.HEAT_CONDUCTOR.get(), pos, state);
    }

    long celsius() {
        return Math.round(Temperature.kelvinToCelsius(heat.kelvin(level, worldPosition)));
    }

    @Override
    public void onLoad() {
        super.onLoad();
        heat.join(level, worldPosition);
    }

    @Override
    public void setRemoved() {
        heat.leave(level, worldPosition);
        super.setRemoved();
    }

    @Override
    public void onChunkUnloaded() {
        heat.leave(level, worldPosition);
        super.onChunkUnloaded();
    }

    @Override
    public Map<Quantity, Double> measurements() {
        return Map.of(Quantity.TEMPERATURE, heat.kelvin(level, worldPosition));
    }

    @Override
    protected MigrationChain<CompoundTag> migrationChain() {
        return MIGRATIONS;
    }

    @Override
    protected void writeData(CompoundTag tag, HolderLookup.Provider registries) {
        heat.save(tag, level, worldPosition);
    }

    @Override
    protected void readData(CompoundTag tag, HolderLookup.Provider registries) throws DataCorruptionException {
        heat.load(tag);
    }
}

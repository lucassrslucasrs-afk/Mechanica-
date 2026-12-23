package com.mechanica.industrial.minecraft;

import com.mechanica.api.network.Face;
import com.mechanica.industrial.machine.Machine;
import com.mechanica.industrial.machine.MachineEnvironment;
import com.mechanica.industrial.machine.MachineIssue;
import com.mechanica.industrial.machine.MachineSpec;
import com.mechanica.industrial.machine.MachineStatus;
import com.mechanica.materials.wear.WearProfile;
import com.mechanica.mechanical.NodeSpec;
import com.mechanica.thermal.combustion.FuelSpec;
import com.mechanica.thermal.combustion.FuelSupply;
import com.mechanica.thermal.combustion.VanillaFuels;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** Maquina a fogo, sem eixo. O combustivel fica no primeiro compartimento. */
public abstract class HotMachineBlockEntity extends MachineBlockEntity {
    protected static final int FUEL_SLOT = 0;
    private static final double LIFE_SECONDS = 40.0 * 3600.0;

    private final MachineSpec spec;
    private Machine machine;

    protected HotMachineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState blockState, int slots, double fuelWatts) {
        super(type, pos, blockState, slots);
        spec = MachineSpec.builder(fuelWatts).wear(new WearProfile(LIFE_SECONDS)).build();
        machine = new Machine(spec, MachineStatus.fresh(settings().ambientTemperatureKelvin()));
    }

    @Override
    protected Machine machine() {
        return machine;
    }

    @Override
    protected void restore(MachineStatus status) {
        machine = new Machine(spec, status);
    }

    @Override
    protected Set<Face> shaftEnds() {
        return Set.of();
    }

    @Override
    protected NodeSpec nodeSpec() {
        return NodeSpec.passive();
    }

    protected static double ambientKelvin() {
        return settings().ambientTemperatureKelvin();
    }

    /** Motivo para nem acender, ou vazio. */
    protected Optional<MachineIssue> stopped() {
        return machine.check(environment());
    }

    /** Desgaste conforme o fogo. */
    protected void burned(double fuelJoules) {
        double watts = fuelJoules / TICK_SECONDS;
        machine.count(fuelJoules, 0.0, 0L);
        machine.operated(environment(), watts, watts / spec.ratedWatts(), TICK_SECONDS);
        if (fuelJoules > 0.0) {
            saveLater();
        }
        LitMachineBlock.setLit(level, worldPosition, getBlockState(), fuelJoules > 0.0);
    }

    private static MachineEnvironment environment() {
        return MachineEnvironment.simple(ambientKelvin(), settings().difficulty().wearMultiplier());
    }

    protected static boolean isFuel(ItemStack stack) {
        return VanillaFuels.of(stack).filter(f -> f.kind().burns()).isPresent();
    }

    protected FuelSupply supply() {
        return new FuelSupply() {
            @Override
            public Optional<FuelSpec> peek() {
                return VanillaFuels.of(items.getStackInSlot(FUEL_SLOT));
            }

            @Override
            public void take() {
                ProductionBus.consumed(level, worldPosition, items.extractItem(FUEL_SLOT, 1, false));
            }
        };
    }

    /** Agua encostada em qualquer lado do bloco. */
    static boolean touchesWater(Level level, BlockPos pos) {
        for (Direction d : Direction.values()) {
            if (level.getFluidState(pos.relative(d)).is(FluidTags.WATER)) {
                return true;
            }
        }
        return false;
    }
}

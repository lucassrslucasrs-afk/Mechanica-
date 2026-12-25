package com.mechanica.industrial.minecraft;

import com.mechanica.api.machine.MachineCategory;
import com.mechanica.api.machine.MachineState;
import com.mechanica.api.sensor.Quantity;
import com.mechanica.data.DataCorruptionException;
import com.mechanica.industrial.machine.MachineIssue;
import com.mechanica.industrial.metallurgy.CastingMold;
import com.mechanica.industrial.metallurgy.Foundry;
import com.mechanica.industrial.metallurgy.MetalCharge;
import com.mechanica.physics.units.Temperature;
import com.mechanica.registry.ModBlockEntities;
import com.mechanica.registry.ModMachineCategories;
import com.mechanica.thermal.combustion.CombustionStep;
import com.mechanica.thermal.combustion.FireboxState;
import com.mechanica.thermal.combustion.FireboxStateNbt;
import com.mechanica.thermal.combustion.FireboxStatus;
import com.mechanica.thermal.grid.HeatPort;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;

/** Fundicao: combustivel e tres compartimentos de carga; o metal derretido fica no cadinho. */
public final class FoundryBlockEntity extends HotMachineBlockEntity {
    private static final int SLOTS = 4;
    /** Oito lingotes derretidos, somados um a um, dao um fio a menos que oito vezes um lingote. */
    private static final double ENOUGH = 1.0 - 1.0e-7;
    private static final double FUEL_WATTS = 150_000.0;
    private static final String BURNING = "burning";
    private static final String BATH = "bath";

    private final IItemHandler input = new InsertOnlyHandler(items);
    /** Nulo ate o primeiro uso: os materiais so existem depois que o bloco esta num mundo. */
    private Foundry foundry;
    private double savedKelvin = ambientKelvin();
    private Map<String, MetalCharge.Portion> saved = Map.of();
    private FireboxState savedFire = FireboxState.EMPTY;

    public FoundryBlockEntity(BlockPos pos, BlockState blockState) {
        super(ModBlockEntities.FOUNDRY.get(), pos, blockState, SLOTS, FUEL_WATTS);
    }

    private MetallurgyBook book() {
        return MetallurgyBook.of(level.registryAccess());
    }

    private Foundry foundry() {
        if (foundry == null) {
            MetalCharge charge = Foundry.crucible(savedKelvin, book()::melt);
            saved.forEach((id, portion) -> {
                if (book().melt(id) != null) { // material de um datapack removido
                    charge.restore(id, portion);
                }
            });
            foundry = new Foundry(charge, savedFire);
        }
        return foundry;
    }

    IItemHandler automation() {
        return input;
    }

    @Override
    protected HeatPort heatBody() {
        MetalCharge bath = foundry().charge();
        return new HeatPort() {
            @Override
            public double kelvin() {
                return bath.kelvin();
            }

            @Override
            public double heatCapacity() {
                return bath.capacity();
            }

            @Override
            public boolean wantsHeat() {
                return bath.kelvin() < foundry().targetKelvin(book().alloys());
            }

            @Override
            public void addHeat(double joules) {
                bath.heat(joules);
            }
        };
    }

    @Override
    protected boolean accepts(int slot, ItemStack stack) {
        if (slot == FUEL_SLOT) {
            return isFuel(stack) && (level == null || book().charge(stack) == null); // po de carvao e ingrediente
        }
        return level != null && book().charge(stack) != null;
    }

    @Override
    protected void run(ServerLevel server) {
        Foundry f = foundry();
        Optional<MachineIssue> stop = stopped();
        boolean waiting = stop.isEmpty() && charge(f);
        CombustionStep step = f.tick(stop.isEmpty(), supply(), book().alloys(), ambientKelvin(), TICK_SECONDS);
        burned(step.fuelJoules());
        if (stop.isEmpty()) {
            pour(server, f);
        }
        MachineIssue issue = stop.orElse(f.fireStatus() == FireboxStatus.NO_FUEL && !heatedFromOutside() ? MachineIssue.of(MachineIssue.Kind.NO_FUEL)
                : f.charge().totalKilograms() == 0.0 ? MachineIssue.of(MachineIssue.Kind.NO_INPUT)
                : waiting ? MachineIssue.of(MachineIssue.Kind.OUTPUT_FULL) : null);
        setState(issue == null ? MachineState.OPERATING : issue.state(), issue);
    }

    /** Passa um item por tick para o cadinho; verdadeiro se ha item que nao coube. */
    private boolean charge(Foundry f) {
        for (int i = FUEL_SLOT + 1; i < items.getSlots(); i++) {
            MetallurgyBook.Charge c = book().charge(items.getStackInSlot(i));
            if (c != null) {
                if (!f.fits(c.kilograms())) {
                    return true;
                }
                ProductionBus.consumed(level, worldPosition, items.extractItem(i, 1, false));
                f.charge().add(c.material(), c.kilograms(), ambientKelvin());
                return false;
            }
        }
        return false;
    }

    private void pour(ServerLevel server, Foundry f) {
        BlockPos front = worldPosition.relative(getBlockState().getValue(MachineBlock.FACING));
        if (!server.isLoaded(front) || !(server.getBlockEntity(front) instanceof CastingTableBlockEntity table)) {
            return;
        }
        CastingMold mold = table.mold();
        if (mold.empty() && table.vacant()) {
            f.pourable(m -> {
                MetallurgyBook.Casting c = book().casting(table.moldItem(), m);
                return c != null && f.charge().meltedKilograms(m) >= c.kilograms() * ENOUGH; // so comeca se da para encher
            }).ifPresent(m -> {
                mold.begin(m, book().casting(table.moldItem(), m).kilograms());
                machine().count(0.0, 0.0, 1L);
            });
        }
        if (!mold.empty() && mold.pourFrom(f.charge(), TICK_SECONDS) > 0.0) {
            table.saveLater();
            saveLater();
        }
    }

    @Override
    public Map<Quantity, Double> measurements() {
        Map<Quantity, Double> out = super.measurements();
        out.put(Quantity.TEMPERATURE, foundry().charge().kelvin());
        return out;
    }

    @Override
    protected Component summary() {
        return Component.translatable("machine.mechanica.report.hot", number("%.0f", Temperature.kelvinToCelsius(foundry().charge().kelvin())),
                number("%.0f", 100.0 * machine().wear().effectiveWear()));
    }

    /** Conteudo do cadinho: quilos de cada metal e quanto ja derreteu. */
    @Override
    protected Component details() {
        MutableComponent text = Component.translatable("machine.mechanica.fuel", items.getStackInSlot(FUEL_SLOT).getCount());
        foundry().charge().contents().forEach((id, p) -> {
            if (p.kilograms() >= 0.05) { // sobras de liga nao interessam
                text.append(" | ").append(Component.translatable(book().name(id))).append(" " + number("%.1f", p.kilograms()) + " kg ("
                        + number("%.0f", 100.0 * p.meltedKilograms() / p.kilograms()) + "%)");
            }
        });
        return text;
    }

    @Override
    public MachineCategory category() {
        return ModMachineCategories.METALLURGY.get();
    }

    // ---------- persistencia ----------

    @Override
    protected void writeData(CompoundTag tag, HolderLookup.Provider registries) {
        super.writeData(tag, registries);
        FireboxStateNbt.save(tag, BURNING, foundry == null ? savedFire : foundry.fireState());
        MetalChargeNbt.save(tag, BATH, foundry == null ? savedKelvin : foundry.charge().kelvin(),
                foundry == null ? saved : foundry.charge().contents());
    }

    @Override
    protected void readData(CompoundTag tag, HolderLookup.Provider registries) throws DataCorruptionException {
        FireboxState fire = FireboxStateNbt.load(tag, BURNING);
        MetalChargeNbt.Stored bath = MetalChargeNbt.load(tag, BATH);
        super.readData(tag, registries);
        savedFire = fire;
        savedKelvin = bath.kelvin();
        saved = bath.contents();
        foundry = null;
    }
}

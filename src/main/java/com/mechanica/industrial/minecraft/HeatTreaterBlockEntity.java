package com.mechanica.industrial.minecraft;

import com.mechanica.api.machine.MachineCategory;
import com.mechanica.api.machine.MachineState;
import com.mechanica.api.sensor.Quantity;
import com.mechanica.data.DataCorruptionException;
import com.mechanica.data.validation.Validate;
import com.mechanica.industrial.machine.MachineIssue;
import com.mechanica.industrial.metallurgy.TreatmentFurnace;
import com.mechanica.physics.units.Temperature;
import com.mechanica.registry.ModBlockEntities;
import com.mechanica.registry.ModMachineCategories;
import com.mechanica.thermal.combustion.FireboxState;
import com.mechanica.thermal.combustion.FireboxStateNbt;
import com.mechanica.thermal.combustion.FireboxStatus;
import java.util.Locale;
import com.mechanica.thermal.grid.HeatPort;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;

/** Forno de tratamento: combustivel, peca e resultado. A peca fica no compartimento ate terminar. */
public final class HeatTreaterBlockEntity extends HotMachineBlockEntity {
    private static final int INPUT = 1;
    private static final int OUTPUT = 2;
    private static final double FUEL_WATTS = 50_000.0;
    private static final double MAX_KELVIN = 1.0e5;
    private static final double MAX_SECONDS = 1.0e9;
    private static final String BURNING = "burning";
    private static final String PHASE = "phase";
    private static final String KELVIN = "piece_kelvin";
    private static final String SOAKED = "soaked_seconds";

    private final IItemHandler automation = new InputOutputHandler(items, OUTPUT, OUTPUT + 1);
    private TreatmentFurnace furnace = new TreatmentFurnace(new TreatmentFurnace.State(TreatmentFurnace.Phase.EMPTY, ambientKelvin(), 0.0),
            FireboxState.EMPTY);

    public HeatTreaterBlockEntity(BlockPos pos, BlockState blockState) {
        super(ModBlockEntities.HEAT_TREATER.get(), pos, blockState, 3, FUEL_WATTS);
    }

    private MetallurgyBook book() {
        return MetallurgyBook.of(level.registryAccess());
    }

    @Override
    protected HeatPort heatBody() {
        MetallurgyBook.Treatment t = book().treatment(items.getStackInSlot(INPUT));
        return t == null || !furnace.takesHeat() ? null : new HeatPort() {
            @Override
            public double kelvin() {
                return furnace.state().kelvin();
            }

            @Override
            public double heatCapacity() {
                return TreatmentFurnace.capacity(t.kilograms(), t.specificHeat());
            }

            @Override
            public boolean wantsHeat() {
                return furnace.state().kelvin() < TreatmentFurnace.limitKelvin(t.recipe());
            }

            @Override
            public void addHeat(double joules) {
                furnace.addHeat(joules, heatCapacity());
            }
        };
    }

    @Override
    protected boolean accepts(int slot, ItemStack stack) {
        return switch (slot) {
            case FUEL_SLOT -> isFuel(stack);
            case INPUT -> level != null && book().treatment(stack) != null;
            default -> false;
        };
    }

    @Override
    protected void run(ServerLevel server) {
        MetallurgyBook.Treatment t = book().treatment(items.getStackInSlot(INPUT));
        Optional<MachineIssue> stop = stopped();
        if (t == null) {
            if (furnace.state().phase() != TreatmentFurnace.Phase.EMPTY) {
                furnace.unload(ambientKelvin());
            }
            burned(0.0);
            finish(stop.orElse(MachineIssue.of(MachineIssue.Kind.NO_INPUT)));
            return;
        }
        if (furnace.state().phase() == TreatmentFurnace.Phase.EMPTY && stop.isEmpty()) {
            furnace.load(ambientKelvin());
        }
        boolean moving = furnace.tick(t.recipe(), t.kilograms(), t.specificHeat(), stop.isEmpty(), touchesWater(level, worldPosition), supply(),
                ambientKelvin(), TICK_SECONDS);
        burned(furnace.fireStatus() == FireboxStatus.BURNING ? FUEL_WATTS * TICK_SECONDS : 0.0);
        saveLater();
        if (furnace.state().phase() == TreatmentFurnace.Phase.DONE) {
            if (!items.insertProduct(OUTPUT, t.product())) {
                finish(MachineIssue.of(MachineIssue.Kind.OUTPUT_FULL));
                return;
            }
            ProductionBus.produced(level, worldPosition, t.product());
            ProductionBus.consumed(level, worldPosition, items.extractItem(INPUT, 1, false));
            machine().count(0.0, 0.0, 1L);
            furnace.unload(ambientKelvin());
        }
        finish(stop.orElse(!moving ? MachineIssue.of(MachineIssue.Kind.NO_WATER)
                : furnace.fireStatus() == FireboxStatus.NO_FUEL && !heatedFromOutside() ? MachineIssue.of(MachineIssue.Kind.NO_FUEL) : null));
    }

    private void finish(MachineIssue issue) {
        setState(issue == null ? MachineState.OPERATING : issue.state(), issue);
    }

    @Override
    public Component useEmptyHand(Player player) {
        ItemStack stack = items.getStackInSlot(OUTPUT);
        if (!stack.isEmpty()) {
            items.setStackInSlot(OUTPUT, ItemStack.EMPTY);
            player.getInventory().placeItemBackInInventory(stack);
        }
        return report();
    }

    IItemHandler automation() {
        return automation;
    }

    @Override
    public Map<Quantity, Double> measurements() {
        Map<Quantity, Double> out = super.measurements();
        out.put(Quantity.TEMPERATURE, furnace.state().kelvin());
        return out;
    }

    @Override
    protected Component summary() {
        return Component.translatable("machine.mechanica.report.hot", number("%.0f", Temperature.kelvinToCelsius(furnace.state().kelvin())),
                number("%.0f", 100.0 * machine().wear().effectiveWear()));
    }

    @Override
    protected Component details() {
        return Component.translatable("machine.mechanica.fuel", items.getStackInSlot(FUEL_SLOT).getCount()).append(" | ")
                .append(Component.translatable("machine.mechanica.treatment." + furnace.state().phase().name().toLowerCase(Locale.ROOT)));
    }

    @Override
    public MachineCategory category() {
        return ModMachineCategories.METALLURGY.get();
    }

    // ---------- persistencia ----------

    @Override
    protected void writeData(CompoundTag tag, HolderLookup.Provider registries) {
        super.writeData(tag, registries);
        FireboxStateNbt.save(tag, BURNING, furnace.fireState());
        tag.putString(PHASE, furnace.state().phase().name());
        tag.putDouble(KELVIN, furnace.state().kelvin());
        tag.putDouble(SOAKED, furnace.state().soakedSeconds());
    }

    @Override
    protected void readData(CompoundTag tag, HolderLookup.Provider registries) throws DataCorruptionException {
        FireboxState fire = FireboxStateNbt.load(tag, BURNING);
        TreatmentFurnace.State state = new TreatmentFurnace.State(phase(tag.getString(PHASE)),
                Validate.inRange(tag.getDouble(KELVIN), 1.0e-6, MAX_KELVIN, KELVIN), Validate.inRange(tag.getDouble(SOAKED), 0.0, MAX_SECONDS, SOAKED));
        super.readData(tag, registries);
        furnace = new TreatmentFurnace(state, fire);
    }

    private static TreatmentFurnace.Phase phase(String name) throws DataCorruptionException {
        for (TreatmentFurnace.Phase p : TreatmentFurnace.Phase.values()) {
            if (p.name().equals(name)) {
                return p;
            }
        }
        throw new DataCorruptionException("Etapa desconhecida: '" + name + "'");
    }
}

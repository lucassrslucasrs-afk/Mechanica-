package com.mechanica.industrial.minecraft;

import com.mechanica.api.machine.MachineCategory;
import com.mechanica.data.DataCorruptionException;
import com.mechanica.industrial.engine.EngineSpec;
import com.mechanica.industrial.engine.FuelEngine;
import com.mechanica.industrial.machine.Machine;
import com.mechanica.industrial.machine.MachineEnvironment;
import com.mechanica.industrial.machine.MachineSpec;
import com.mechanica.industrial.machine.MachineStatus;
import com.mechanica.mechanical.Friction;
import com.mechanica.mechanical.NodeSpec;
import com.mechanica.registry.ModMachineCategories;
import com.mechanica.thermal.combustion.FireboxState;
import com.mechanica.thermal.combustion.FireboxStateNbt;
import com.mechanica.thermal.combustion.FuelSpec;
import com.mechanica.thermal.combustion.FuelSupply;
import com.mechanica.thermal.combustion.VanillaFuels;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;

/** Motor que queima itens e gira o eixo que sai por tras. */
public abstract class EngineBlockEntity extends MachineBlockEntity {
    private static final String BURNING = "burning";
    private static final Friction BEARINGS = new Friction(5.0, 0.1);

    private final IItemHandler input = new InsertOnlyHandler(items);
    private MachineSpec machineSpec;
    private EngineSpec engineSpec;
    private double inertia;
    private FuelEngine engine;
    private double inputWatts;

    protected EngineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState blockState, int fuelSlots, MachineSpec machineSpec,
                                EngineSpec engineSpec, double inertia) {
        super(type, pos, blockState, fuelSlots);
        this.machineSpec = machineSpec;
        this.engineSpec = engineSpec;
        this.inertia = inertia;
        this.engine = create(MachineStatus.fresh(settings().ambientTemperatureKelvin()), FireboxState.EMPTY);
    }

    private FuelEngine create(MachineStatus status, FireboxState burning) {
        return new FuelEngine(new Machine(machineSpec, status), engineSpec, burning);
    }

    /** O motor mudou de tamanho: guarda temperatura, desgaste e combustivel, e entra de novo na rede. */
    protected final void resize(MachineSpec newMachine, EngineSpec newEngine, double newInertia) {
        machineSpec = newMachine;
        engineSpec = newEngine;
        inertia = newInertia;
        engine = create(engine.machine().status(), engine.fuelState());
        rejoin();
    }

    @Override
    protected NodeSpec nodeSpec() {
        inputWatts = 0.0;
        return NodeSpec.source(engineSpec.torque(), 0.0, 1).withInertia(inertia).withFriction(BEARINGS);
    }

    @Override
    protected Machine machine() {
        return engine.machine();
    }

    @Override
    protected boolean accepts(int slot, ItemStack stack) {
        return fuelOf(stack).filter(f -> f.kind().burns()).isPresent();
    }

    /** O combustivel de um item; vazio se nao serve. Motores de combustivel liquido trocam isto. */
    protected Optional<FuelSpec> fuelOf(ItemStack stack) {
        return VanillaFuels.of(stack);
    }

    /** So recebe: um funil embaixo nao rouba o combustivel. */
    IItemHandler automation() {
        return input;
    }

    @Override
    protected void run(ServerLevel server) {
        FuelEngine.Step step = engine.tick(MachineEnvironment.simple(settings().ambientTemperatureKelvin(), settings().difficulty().wearMultiplier()),
                supply(), shaftState(), TICK_SECONDS);
        setState(step.state(), step.issue());
        setInput(server, step.inputWatts());
        if (step.fuelJoules() > 0.0) {
            saveLater();
        }
    }

    /** Corta o fogo e deixa esfriar, sem queimar nada. */
    protected final void idle(ServerLevel server) {
        engine.machine().operated(MachineEnvironment.simple(settings().ambientTemperatureKelvin(), settings().difficulty().wearMultiplier()),
                0.0, 0.0, TICK_SECONDS);
        setInput(server, 0.0);
    }

    private void setInput(ServerLevel server, double watts) {
        if (watts != inputWatts) {
            inputWatts = watts;
            LevelShafts.get(server).setInputPower(worldPosition, inputWatts);
        }
        LitMachineBlock.setLit(server, worldPosition, getBlockState(), inputWatts > 0.0);
    }

    private FuelSupply supply() {
        return new FuelSupply() {
            private int slot() {
                for (int i = 0; i < items.getSlots(); i++) {
                    if (!items.getStackInSlot(i).isEmpty()) {
                        return i;
                    }
                }
                return 0;
            }

            @Override
            public Optional<FuelSpec> peek() {
                return fuelOf(items.getStackInSlot(slot()));
            }

            @Override
            public void take() {
                ProductionBus.consumed(level, worldPosition, items.extractItem(slot(), 1, false));
            }
        };
    }

    @Override
    protected Component details() {
        int count = 0;
        for (int i = 0; i < items.getSlots(); i++) {
            count += items.getStackInSlot(i).getCount();
        }
        return Component.translatable("machine.mechanica.fuel", count);
    }

    @Override
    public MachineCategory category() {
        return ModMachineCategories.ENGINE.get();
    }

    // ---------- persistencia ----------

    @Override
    protected void restore(MachineStatus status) {
        engine = create(status, engine.fuelState());
    }

    @Override
    protected void writeData(CompoundTag tag, HolderLookup.Provider registries) {
        super.writeData(tag, registries);
        FireboxStateNbt.save(tag, BURNING, engine.fuelState());
    }

    @Override
    protected void readData(CompoundTag tag, HolderLookup.Provider registries) throws DataCorruptionException {
        FireboxState burning = FireboxStateNbt.load(tag, BURNING);
        super.readData(tag, registries);
        engine = create(engine.machine().status(), burning);
    }
}

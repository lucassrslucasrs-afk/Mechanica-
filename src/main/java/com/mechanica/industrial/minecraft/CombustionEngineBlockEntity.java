package com.mechanica.industrial.minecraft;

import com.mechanica.api.network.Face;
import com.mechanica.industrial.combustion.EngineLayout;
import com.mechanica.industrial.combustion.EnginePart;
import com.mechanica.industrial.combustion.EnginePerformance;
import com.mechanica.industrial.engine.EngineSpec;
import com.mechanica.industrial.engine.FuelEngineSpecs;
import com.mechanica.industrial.machine.MachineIssue;
import com.mechanica.registry.ModBlockEntities;
import com.mechanica.structures.minecraft.LevelStructureView;
import com.mechanica.thermal.combustion.FuelSpec;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Motor montado: refaz o reconhecimento quando as pecas mudam e roda pela fisica de motor de sempre. Com a montagem
 * incompleta nada queima, e o clique diz o que falta.
 */
public final class CombustionEngineBlockEntity extends EngineBlockEntity implements IndustrialController {
    private static final int FUEL_SLOTS = 9;
    /** Ticks entre buscas: as pecas sao blocos comuns e nao avisam quando mudam. */
    private static final int INTERVAL = 20;
    private static final double PROTECT_WEAR = 0.95;

    private EngineLayout layout = EngineLayout.empty();
    private int wait;
    private boolean protect = true;
    private boolean protectStop;

    public CombustionEngineBlockEntity(BlockPos pos, BlockState blockState) {
        super(ModBlockEntities.COMBUSTION_ENGINE.get(), pos, blockState, FUEL_SLOTS, FuelEngineSpecs.MACHINE, EngineSpec.STANDARD, 10.0);
    }

    public EngineLayout layout() {
        return layout;
    }

    @Override
    protected Optional<FuelSpec> fuelOf(ItemStack stack) {
        if (!(stack.getItem() instanceof FuelCanisterItem canister)) {
            return Optional.empty();
        }
        // cabecote errado para o combustivel: nao queima, e o painel diz falta de combustivel
        return layout.ignition() == null || layout.ignition().burns(canister.kind()) ? Optional.of(canister.fuel()) : Optional.empty();
    }

    @Override
    protected boolean accepts(int slot, ItemStack stack) {
        return stack.getItem() instanceof FuelCanisterItem;
    }

    @Override
    protected Set<Face> shaftEnds() {
        // a forca sai pelo lado oposto ao virabrequim; sem motor reconhecido, por tras, como os outros motores
        return layout.valid() && layout.coupling() != null ? Set.of(layout.coupling().opposite()) : super.shaftEnds();
    }

    @Override
    protected void run(ServerLevel server) {
        if (refresh(server) && layout.valid()) {
            resize(EnginePerformance.machine(layout), EnginePerformance.engine(layout), EnginePerformance.inertia(layout));
        }
        if (protect && isOn() && machine().wear().effectiveWear() >= PROTECT_WEAR) {
            switchOn(false); // para antes de quebrar
            protectStop = true;
        }
        if (layout.valid()) {
            super.run(server);
            return;
        }
        idle(server);
        MachineIssue issue = MachineIssue.of(MachineIssue.Kind.BAD_STRUCTURE);
        setState(issue.state(), issue);
    }

    /** @return verdadeiro se o motor mudou */
    private boolean refresh(ServerLevel level) {
        if (wait-- > 0) {
            return false;
        }
        wait = INTERVAL - 1;
        Optional<EngineLayout> now = EngineLayout.scan(LevelStructureView.toGridPos(worldPosition), p -> {
            BlockPos at = LevelStructureView.toBlockPos(p);
            if (!level.isLoaded(at)) {
                return null;
            }
            Block block = level.getBlockState(at).getBlock();
            return block instanceof EnginePartBlock part ? Optional.of(new EngineLayout.Cell(part.part()))
                    : block instanceof CombustionEngineBlock ? Optional.of(EngineLayout.Cell.CONTROLLER) : Optional.empty();
        });
        if (now.isEmpty() || now.get().equals(layout)) {
            return false;
        }
        boolean ends = !shaftEnds().equals(shaftEndsFor(now.get()));
        layout = now.get();
        if (ends && !layout.valid()) {
            resize(FuelEngineSpecs.MACHINE, EngineSpec.STANDARD, 10.0); // volta a ponta de tras na rede
        }
        return true;
    }

    private Set<Face> shaftEndsFor(EngineLayout l) {
        return l.valid() && l.coupling() != null ? Set.of(l.coupling().opposite()) : super.shaftEnds();
    }

    @Override
    protected Component details() {
        return super.details().copy().append(" | ").append(describe());
    }

    /** "Motor diesel em V de 8 cilindros, M2, 151 kW a 1800 RPM" ou o que falta. */
    public Component describe() {
        MutableComponent text = Component.empty();
        if (!layout.valid()) {
            String separator = "";
            for (EngineLayout.Problem p : layout.problems()) {
                text.append(separator).append(p.part() == null ? Component.translatable(p.kind().translationKey(), p.count())
                        : Component.translatable(p.kind().translationKey(), p.count(), Component.translatable(p.part().translationKey())));
                separator = ", ";
            }
            return text;
        }
        text.append(Component.translatable("engine.mechanica.recognized", Component.translatable("engine.mechanica.ignition." + layout.ignition().name().toLowerCase(Locale.ROOT)),
                Component.translatable(layout.configuration().translationKey()), layout.cylinders(), EnginePerformance.capacity(layout).name(),
                Math.round(EnginePerformance.watts(layout) / 1000.0), Math.round(layout.ignition().crankRpm()), Math.round(EnginePerformance.crankTorque(layout))));
        int short_ = EnginePerformance.coolersShort(layout);
        if (short_ > 0) {
            text.append(", ").append(Component.translatable("engine.mechanica.coolers_short", short_));
        }
        return text;
    }

    /** Pecas do motor, para a ficha: quantas de cada. */
    public int count(EnginePart part) {
        return layout.count(part);
    }

    @Override
    protected void writeData(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.writeData(tag, registries);
        com.mechanica.structures.minecraft.BuiltVehicleEngine.write(tag, vehicleSize(), layout.coupling() == null ? null : layout.coupling().opposite());
        com.mechanica.structures.minecraft.BuiltVehicleEngine.writeFuel(tag, items, this::canisterJoules);
    }

    @Override
    protected void readData(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) throws com.mechanica.data.DataCorruptionException {
        super.readData(tag, registries);
        com.mechanica.structures.minecraft.BuiltVehicleEngine.readFuel(tag, items, this::canisterJoules);
    }

    private double canisterJoules(ItemStack stack) {
        return fuelOf(stack).map(com.mechanica.thermal.combustion.FuelSpec::energyJoules).orElse(0.0);
    }

    /** O motor como um veiculo o ve: potencia, peso, rendimento e calor pelas pecas; nulo se incompleto. */
    private com.mechanica.structures.vehicle.EngineSize vehicleSize() {
        return layout.valid() ? com.mechanica.structures.vehicle.EngineSize.built(com.mechanica.structures.vehicle.EngineSize.Built.COMBUSTION, EnginePerformance.watts(layout),
                EnginePerformance.massKg(layout), layout.ignition().efficiency(), EnginePerformance.conductance(layout)) : null;
    }

    @Override
    public PanelView panel() {
        boolean ok = layout.valid();
        double omega = shaftState().omega();
        double out = Math.abs(shaftState().powerWatts());
        double rated = ok ? EnginePerformance.watts(layout) : 0.0;
        java.util.List<Component> missing = new java.util.ArrayList<>();
        for (EngineLayout.Problem p : layout.problems()) {
            missing.add(p.part() == null ? Component.translatable(p.kind().translationKey(), p.count())
                    : Component.translatable(p.kind().translationKey(), p.count(), Component.translatable(p.part().translationKey())));
        }
        java.util.List<Component> alerts = new java.util.ArrayList<>();
        MachineIssue issue = issue();
        if (issue != null) {
            alerts.add(statusText());
        }
        if (ok && EnginePerformance.coolersShort(layout) > 0) {
            alerts.add(Component.translatable("engine.mechanica.coolers_short", EnginePerformance.coolersShort(layout)));
        }
        if (protectStop && !isOn()) {
            alerts.add(Component.translatable("panel.mechanica.protect_stop"));
        }
        double wear = machine().wear().effectiveWear();
        java.util.List<Component> care = wear >= 0.3 ? java.util.List.of(Component.translatable("panel.mechanica.engine_wear", Math.round(100.0 * wear))) : java.util.List.of();
        double eff = ok ? layout.ignition().efficiency() : 0.0;
        java.util.Map<EnginePart, Integer> counts = new java.util.EnumMap<>(EnginePart.class);
        for (EnginePart p : EnginePart.values()) {
            counts.put(p, layout.count(p));
        }
        return new PanelView(Component.translatable("block.mechanica.combustion_engine"),
                ok ? Component.translatable("panel.mechanica.config.engine", Component.translatable("engine.mechanica.ignition." + layout.ignition().name().toLowerCase(Locale.ROOT)),
                        Component.translatable(layout.configuration().translationKey()), layout.cylinders(), EnginePerformance.capacity(layout).name())
                        : Component.translatable("panel.mechanica.incomplete"),
                state(), isOn(), (float) (Math.abs(omega) * 60.0 / (2.0 * Math.PI)), (float) (Math.abs(omega) > 0.1 ? out / Math.abs(omega) : 0.0), (float) out, (float) rated,
                eff > 0.0 ? (float) (out / eff) : 0.0F, (float) machine().kelvin(), (float) EnginePerformance.MAX_KELVIN, (float) eff, rated > 0.0 ? (float) (out / rated) : 0.0F,
                (float) wear, PanelText.parts(counts, EnginePart::translationKey), missing, alerts, care, canThrottle() ? PanelView.POWER : 0, (float) throttle(), 1.0F, 0, protect);
    }

    @Override
    public void command(Command command, double value) {
        switch (command) {
            case ON, START -> {
                switchOn(true);
                protectStop = false;
            }
            case OFF -> switchOn(false);
            case POWER -> {
                if (canThrottle()) {
                    setThrottle(value);
                }
            }
            case PROTECT -> protect = value > 0.5;
            case SERVICE -> machine().repair(1.0);
            default -> { }
        }
        setChanged();
    }
}
